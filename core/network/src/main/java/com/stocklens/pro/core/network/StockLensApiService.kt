package com.stocklens.pro.core.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class HealthResponseDto(val status: String, val data_mode: String, val version: String)
data class MarketOverviewDto(val indices: List<IndexDto>, val breadth: BreadthDto, val session: String, val data_mode: String)
data class IndexDto(val symbol: String, val name: String, val value: Double, val change: Double, val change_percent: Double)
data class BreadthDto(val advances: Int, val declines: Int, val unchanged: Int, val sentiment_score: Double)
data class ScreenerRequestDto(val expression: String, val sort_by: String = "market_cap", val descending: Boolean = true, val limit: Int = 100)
data class ScreenerResponseDto(val total_matches: Int, val expression: String, val symbols: List<String>)
data class StockQuoteDto(val symbol: String, val name: String, val exchange: String, val price: Double, val change_percent: Double)

interface StockLensApiService {
    @GET("health")
    suspend fun health(): HealthResponseDto

    @GET("markets/overview")
    suspend fun marketOverview(): MarketOverviewDto

    @GET("stocks/search")
    suspend fun searchStocks(@Query("q") query: String): List<StockQuoteDto>

    @GET("stocks/{symbol}/quote")
    suspend fun getQuote(@Path("symbol") symbol: String): StockQuoteDto

    @POST("screener/execute")
    suspend fun executeScreener(@Body body: ScreenerRequestDto): ScreenerResponseDto
}
