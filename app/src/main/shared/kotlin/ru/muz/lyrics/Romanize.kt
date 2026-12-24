package ru.muz.lyrics

private val latinByCyrillic = mapOf(
    'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "yo",
    'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m",
    'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
    'ф' to "f", 'х' to "kh", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "shch",
    'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya",
)

internal fun Lyrics.romanized(): Lyrics = copy(lines = lines.map { line ->
    line.copy(
        text = romanizeCyrillic(line.text),
        words = line.words.map { word -> word.copy(text = romanizeCyrillic(word.text)) },
    )
})

private fun romanizeCyrillic(value: String): String = buildString(value.length) {
    for (character in value) {
        val replacement = latinByCyrillic[character.lowercaseChar()]
        if (replacement == null) append(character)
        else if (character.isUpperCase() && replacement.isNotEmpty()) {
            append(replacement[0].uppercaseChar())
            append(replacement.substring(1))
        } else append(replacement)
    }
}
