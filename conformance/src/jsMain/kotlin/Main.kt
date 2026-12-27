package com.appdimens.kmp.custom

@JsModule("fs")
@JsNonModule
private external object Fs {
    fun readFileSync(path: String, encoding: String): String
    fun writeFileSync(path: String, text: String)
}

fun main() {
    val args = js("process.argv") as Array<String>
    Fs.writeFileSync(args[args.size - 1], answerAll(Fs.readFileSync(args[args.size - 2], "utf8")))
}
