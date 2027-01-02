package io.github.raghavsatyadev.appkit.energy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

/**
 * Desktop JVM and iOS. Skia bakes uniforms into each shader; caches the last [ShaderBrush] when
 * uniform values have not changed so static surfaces (such as [GlassPanel] rim glow) allocate zero
 * native shaders on idle repaints.
 */
actual class EnergyShader(source: String) {
  private val builder = RuntimeShaderBuilder(RuntimeEffect.makeForShader(source))
  private val cache = HashMap<String, FloatArray>(8)
  private var cachedBrush: Brush? = null
  private var dirty = true

  actual fun set(name: String, a: Float) {
    val cur = cache[name]
    if (cur != null && cur.size == 1 && cur[0] == a) return
    cache[name] = floatArrayOf(a)
    builder.uniform(name, a)
    dirty = true
  }

  actual fun set(name: String, a: Float, b: Float) {
    val cur = cache[name]
    if (cur != null && cur.size == 2 && cur[0] == a && cur[1] == b) return
    cache[name] = floatArrayOf(a, b)
    builder.uniform(name, a, b)
    dirty = true
  }

  actual fun set(name: String, a: Float, b: Float, c: Float) {
    val cur = cache[name]
    if (cur != null && cur.size == 3 && cur[0] == a && cur[1] == b && cur[2] == c) return
    cache[name] = floatArrayOf(a, b, c)
    builder.uniform(name, a, b, c)
    dirty = true
  }

  actual fun set(name: String, a: Float, b: Float, c: Float, d: Float) {
    val cur = cache[name]
    if (cur != null && cur.size == 4 && cur[0] == a && cur[1] == b && cur[2] == c && cur[3] == d) return
    cache[name] = floatArrayOf(a, b, c, d)
    builder.uniform(name, a, b, c, d)
    dirty = true
  }

  actual val brush: Brush
    get() {
      val existing = cachedBrush
      if (!dirty && existing != null) return existing
      return ShaderBrush(builder.makeShader().asComposeShader()).also {
        cachedBrush = it
        dirty = false
      }
    }
}

actual fun supportsEnergyShaders(): Boolean = true

@Composable
actual fun rememberEnergyShader(source: String): EnergyShader? =
  remember(source) { runCatching { EnergyShader(source) }.getOrNull() }
