package com.pokecollector.app.data.local

import androidx.room.TypeConverter
import com.pokecollector.app.domain.model.CardCondition
import com.pokecollector.app.domain.model.CardEdition
import com.pokecollector.app.domain.model.CardFinish
import com.pokecollector.app.domain.model.CardLanguage

class RoomConverters {
    @TypeConverter fun languageToString(value: CardLanguage): String = value.name
    @TypeConverter fun stringToLanguage(value: String): CardLanguage =
        runCatching { CardLanguage.valueOf(value) }.getOrDefault(CardLanguage.UNKNOWN)

    @TypeConverter fun finishToString(value: CardFinish): String = value.name
    @TypeConverter fun stringToFinish(value: String): CardFinish =
        runCatching { CardFinish.valueOf(value) }.getOrDefault(CardFinish.UNKNOWN)

    @TypeConverter fun editionToString(value: CardEdition): String = value.name
    @TypeConverter fun stringToEdition(value: String): CardEdition =
        runCatching { CardEdition.valueOf(value) }.getOrDefault(CardEdition.UNKNOWN)

    @TypeConverter fun conditionToString(value: CardCondition): String = value.name
    @TypeConverter fun stringToCondition(value: String): CardCondition =
        runCatching { CardCondition.valueOf(value) }.getOrDefault(CardCondition.UNKNOWN)

    @TypeConverter fun sourceIdsToString(value: Map<String, String>): String =
        value.entries.joinToString("\n") { (key, item) ->
            "${key.replace("%", "%25").replace("=", "%3D")}=${item.replace("%", "%25").replace("\n", "%0A").replace("=", "%3D")}"
        }

    @TypeConverter fun stringToSourceIds(value: String): Map<String, String> =
        if (value.isBlank()) emptyMap() else value.lineSequence().mapNotNull { line ->
            val split = line.indexOf('=')
            if (split < 0) null else {
                fun decode(part: String) = part.replace("%3D", "=").replace("%0A", "\n").replace("%25", "%")
                decode(line.substring(0, split)) to decode(line.substring(split + 1))
            }
        }.toMap()
}
