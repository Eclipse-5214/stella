package co.stellarskys.stella.api.lumina.primitives

import org.joml.Matrix3x2f

abstract class Entry(val transform: Matrix3x2f) { abstract val box: Rect }
data class Rect(val x: Float, val y: Float, val w: Float, val h: Float)