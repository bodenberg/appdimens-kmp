package com.appdimens.kmp.custom

import java.io.File

fun main(args: Array<String>) {
    File(args[1]).writeText(answerAll(File(args[0]).readText()))
}
