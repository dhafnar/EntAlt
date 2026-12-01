package si.hafnar.entalt

import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import si.hafnar.entalt.data.EntiaApi
import si.hafnar.entalt.data.OpenMeteoApi

class WeatherApiTest {

    @Test
    fun fetchTemperatureParsesCurrentTemperatureAndRejectsInvalidValues() = runBlocking {
        val server = MockWebServer()
        server.start()
        val client = EntiaApi.defaultClient()
        try {
            val api = OpenMeteoApi(
                client = client,
                forecastBaseUrl = server.url("/").toString(),
                geocodingBaseUrl = server.url("/").toString(),
            )
            server.enqueue(MockResponse().setBody("""{"current":{"temperature_2m":6.4}}"""))
            assertEquals(6.4, api.fetchTemperature(46.0569, 14.5058), 0.001)

            server.enqueue(MockResponse().setBody("""{"current":{"temperature_2m":999.0}}"""))
            val outOfRange = runCatching { api.fetchTemperature(46.0, 14.5) }
            assertTrue(outOfRange.exceptionOrNull() is IOException)

            server.enqueue(MockResponse().setBody("""{"current":{}}"""))
            val missing = runCatching { api.fetchTemperature(46.0, 14.5) }
            assertTrue(missing.exceptionOrNull() is IOException)

            server.enqueue(MockResponse().setResponseCode(500).setBody("error"))
            val serverErr = runCatching { api.fetchTemperature(46.0, 14.5) }
            assertTrue(serverErr.exceptionOrNull() is IOException)
        } finally {
            client.connectionPool.evictAll()
            client.dispatcher.executorService.shutdown()
            server.shutdown()
        }
    }

    @Test
    fun searchLocationsParsesResultsAndHandlesEmpty() = runBlocking {
        val server = MockWebServer()
        server.start()
        val client = EntiaApi.defaultClient()
        try {
            val api = OpenMeteoApi(
                client = client,
                forecastBaseUrl = server.url("/").toString(),
                geocodingBaseUrl = server.url("/").toString(),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"results":[{"name":"Ljubljana","country_code":"SI","latitude":46.0569,"longitude":14.5058}]}"""
                )
            )
            val found = api.searchLocations("Ljubljana")
            assertEquals(1, found.size)
            assertEquals("Ljubljana, SI", found.single().name)
            assertEquals(46.0569, found.single().latitude, 0.0001)
            assertEquals(14.5058, found.single().longitude, 0.0001)

            server.enqueue(MockResponse().setBody("""{"generationtime_ms":0.2}"""))
            assertTrue(api.searchLocations("Nowhere").isEmpty())

            // Short query does not call the server.
            assertTrue(api.searchLocations("a").isEmpty())
            assertEquals(2, server.requestCount)
        } finally {
            client.connectionPool.evictAll()
            client.dispatcher.executorService.shutdown()
            server.shutdown()
        }
    }
}
