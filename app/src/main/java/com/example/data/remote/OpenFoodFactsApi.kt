package com.example.data.remote

import com.example.data.local.FoodItemEntity
import com.example.data.model.FoodSource
import com.example.data.model.ProteinQualityScorer
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OffSearchResponse(
    @Json(name = "products") val products: List<OffProduct> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OffBarcodeResponse(
    @Json(name = "status") val status: Int = 0,
    @Json(name = "code") val code: String? = null,
    @Json(name = "product") val product: OffProduct? = null
)

@JsonClass(generateAdapter = true)
data class OffProduct(
    @Json(name = "code") val code: String? = null,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "brands") val brands: String? = null,
    @Json(name = "serving_quantity") val servingQuantity: Any? = null,
    @Json(name = "image_front_url") val imageFrontUrl: String? = null,
    @Json(name = "image_front_small_url") val imageFrontSmallUrl: String? = null,
    @Json(name = "ingredients_text") val ingredientsText: String? = null,
    @Json(name = "nutriments") val nutriments: OffNutriments? = null
)

@JsonClass(generateAdapter = true)
data class OffNutriments(
    @Json(name = "energy-kcal_100g") val energyKcal100g: Double? = null,
    @Json(name = "energy-kj_100g") val energyKj100g: Double? = null,
    @Json(name = "proteins_100g") val proteins100g: Double? = null,
    @Json(name = "carbohydrates_100g") val carbohydrates100g: Double? = null,
    @Json(name = "fat_100g") val fat100g: Double? = null,
    @Json(name = "fiber_100g") val fiber100g: Double? = null,
    @Json(name = "sugars_100g") val sugars100g: Double? = null,
    @Json(name = "saturated-fat_100g") val saturatedFat100g: Double? = null,
    @Json(name = "sodium_100g") val sodium100g: Double? = null
)

interface OpenFoodFactsApi {
    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") query: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 24,
        @Query("fields") fields: String =
            "code,product_name,brands,serving_quantity,image_front_url,image_front_small_url,ingredients_text,nutriments"
    ): OffSearchResponse

    @GET("api/v2/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String =
            "code,product_name,brands,serving_quantity,image_front_url,image_front_small_url,ingredients_text,nutriments"
    ): OffBarcodeResponse
}

object OpenFoodFactsClient {
    private const val BASE_URL = "https://world.openfoodfacts.org/"

    val api: OpenFoodFactsApi by lazy {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "TrackBratAndroid/1.0 (OpenFoodFacts integration)")
                    .build()
                chain.proceed(req)
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenFoodFactsApi::class.java)
    }
}

fun OffProduct.toFoodEntity(fallbackBarcode: String? = null): FoodItemEntity? {
    val cleanName = productName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val nutr = nutriments ?: return null
    val kcal = nutr.energyKcal100g?.toFloat()
        ?: nutr.energyKj100g?.let { (it / 4.184).toFloat() }
        ?: return null
    val protein = (nutr.proteins100g ?: 0.0).toFloat().coerceAtLeast(0f)
    val carbs = (nutr.carbohydrates100g ?: 0.0).toFloat().coerceAtLeast(0f)
    val fat = (nutr.fat100g ?: 0.0).toFloat().coerceAtLeast(0f)
    val fiber = (nutr.fiber100g ?: 0.0).toFloat().coerceAtLeast(0f)
    val sugar = (nutr.sugars100g ?: 0.0).toFloat().coerceAtLeast(0f)
    val satFat = (nutr.saturatedFat100g ?: 0.0).toFloat().coerceAtLeast(0f)
    val sodiumMg = ((nutr.sodium100g ?: 0.0) * 1000.0).toFloat().coerceAtLeast(0f)
    val barcodeValue = code?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackBarcode
    val servingG = when (val raw = servingQuantity) {
        is Number -> raw.toFloat().takeIf { it in 5f..1000f } ?: 100f
        is String -> raw.toFloatOrNull()?.takeIf { it in 5f..1000f } ?: 100f
        else -> 100f
    }
    val brandClean = brands?.split(",")?.firstOrNull()?.trim().orEmpty()
    val assessment = ProteinQualityScorer.assess(
        name = cleanName,
        brand = brandClean,
        ingredients = ingredientsText.orEmpty(),
        proteinPer100g = protein,
        kcalPer100g = kcal
    )
    val id = barcodeValue?.let { "off_$it" } ?: "off_${cleanName.hashCode()}_${brandClean.hashCode()}"

    return FoodItemEntity(
        id = id,
        name = cleanName,
        brand = brandClean,
        barcode = barcodeValue,
        servingSizeG = servingG,
        kcalPer100g = kcal.coerceAtLeast(0f),
        proteinPer100g = protein,
        carbsPer100g = carbs,
        fatPer100g = fat,
        fiberPer100g = fiber,
        sugarPer100g = sugar,
        saturatedFatPer100g = satFat,
        sodiumMgPer100g = sodiumMg,
        source = FoodSource.OPEN_FOOD_FACTS.name,
        proteinQualityScore = assessment.score,
        pdcaas = assessment.pdcaas,
        diaas = assessment.diaas,
        leucinePer100g = assessment.leucinePer100g,
        proteinCategory = assessment.category.name,
        aminoProfileNote = assessment.note,
        imageUrl = imageFrontUrl?.takeIf { it.isNotBlank() } ?: imageFrontSmallUrl?.takeIf { it.isNotBlank() },
        isFavorite = false,
        isCachedOffline = false,
        lastUsedAt = System.currentTimeMillis()
    )
}
