package unf1x.url.shortener.generator

import org.springframework.stereotype.Component

@Component
class ShortCodeGenerator {
    val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    fun generate(): String{
        val strB = StringBuilder()
        repeat(6){
            val symbol = alphabet.random()
            strB.append(symbol)
        }
        return strB.toString()
    }
}
