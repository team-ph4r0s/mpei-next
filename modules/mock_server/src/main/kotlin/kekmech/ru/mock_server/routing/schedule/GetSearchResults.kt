package kekmech.ru.mock_server.routing.schedule

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.get
import kekmech.ru.mock_server.randomResponseDelay
import kekmech.ru.mock_server.routing.schedule.model.MpeiSearchResultDto

private val AllowedSearchTypes = setOf("group", "person")

private val MockSearchCatalog = listOf(
    MpeiSearchResultDto(
        id = 12345L,
        label = "Сэ-12-21",
        description = "Институт энергомашиностроения и механики | Очная",
        type = "group",
    ),
    MpeiSearchResultDto(
        id = 123456L,
        label = "С-12-16",
        description = "Давно выпустившаяся группа",
        type = "group",
    ),
    MpeiSearchResultDto(
        id = 1234567L,
        label = "Бободжанов Абдухафиз Абдурасулович",
        description = "Кафедра высшей математики",
        type = "person",
    ),
)

internal fun Routing.getSearchResults() {
    get("/api/search") {
        randomResponseDelay()
        val type = call.request.queryParameters["type"]?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (type != null && type !in AllowedSearchTypes) {
            call.respond(HttpStatusCode.BadRequest)
            return@get
        }
        val term = call.request.queryParameters["term"]?.trim().orEmpty()
        call.respond(filterSearchResults(term = term, type = type))
    }
}

private fun filterSearchResults(
    term: String,
    type: String?,
): List<MpeiSearchResultDto> =
    MockSearchCatalog.filter { item ->
        val matchesType = type == null || item.type.equals(type, ignoreCase = true)
        val matchesTerm = term.isEmpty() ||
            item.label.contains(term, ignoreCase = true) ||
            item.description.orEmpty().contains(term, ignoreCase = true)
        matchesType && matchesTerm
    }
