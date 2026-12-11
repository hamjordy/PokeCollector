package com.pokecollector.app.data

import com.pokecollector.app.domain.model.CardPrinting
import com.pokecollector.app.domain.model.ProviderPriceCandidate

/**
 * App-facing boundary for price refreshes.
 *
 * Implementations must call PokéCollector's authenticated backend, never a
 * third-party pricing API directly. Provider secrets must remain server-side.
 */
interface MarketPriceGateway {
    suspend fun fetchCandidates(
        printings: List<CardPrinting>,
        currencyCode: String = "EUR"
    ): MarketPriceFetchResult
}

sealed interface MarketPriceFetchResult {
    data class Success(
        val candidates: List<ProviderPriceCandidate>,
        val fetchedAtEpochMillis: Long,
        val provider: String
    ) : MarketPriceFetchResult

    data class Unavailable(
        val reason: UnavailableReason,
        val retryAfterSeconds: Long? = null
    ) : MarketPriceFetchResult
}

enum class UnavailableReason {
    NOT_CONFIGURED,
    UNAUTHORIZED,
    RATE_LIMITED,
    PROVIDER_UNAVAILABLE,
    INVALID_RESPONSE,
    NETWORK_ERROR
}
