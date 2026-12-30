package io.github.raghavsatyadev.appkit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val MAX_DOTS = 8

/**
 * A pager of cards standing on a shelf: the neighbours of the centred card tilt away, sit lower and
 * shrink a little, following the finger. They stay flat with motion off. [onSettledItemChanged]
 * runs, with a tick, each time the pager comes to rest on another page; not for the first one.
 */
@Composable
fun <T> ShelfPager(
  items: List<T>,
  modifier: Modifier = Modifier,
  pagerState: PagerState = rememberPagerState(pageCount = { items.size }),
  key: ((index: Int, item: T) -> Any)? = null,
  contentPadding: PaddingValues = PaddingValues(horizontal = 36.dp),
  pageSpacing: Dp = 14.dp,
  maxTiltDegrees: Float = 5f,
  neighborDrop: Dp = 10.dp,
  neighborScale: Float = 0.94f,
  showIndicator: Boolean = true,
  onSettledItemChanged: (index: Int, item: T) -> Unit = { _, _ -> },
  pageDescription: ((page: Int, pageCount: Int) -> String)? = null,
  cardContent: @Composable (index: Int, item: T, isCentered: Boolean) -> Unit,
) {
  val motion = animationsEnabled()
  val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
  val currentItems by rememberUpdatedState(items)
  val currentOnSettled by rememberUpdatedState(onSettledItemChanged)
  val currentHaptics by rememberUpdatedState(rememberAppHaptics())
  LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.settledPage }
      .distinctUntilChanged()
      .drop(1)
      .collect { page ->
        currentHaptics.tick()
        if (page in currentItems.indices) currentOnSettled(page, currentItems[page])
      }
  }
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxWidth(),
      contentPadding = contentPadding,
      pageSpacing = pageSpacing,
      beyondViewportPageCount = 1,
      key =
        key?.let { itemKey ->
          { page -> if (page in items.indices) itemKey(page, items[page]) else page }
        },
    ) { page ->
      if (page in items.indices) {
        val isCentered by
          remember(pagerState, page) { derivedStateOf { pagerState.currentPage == page } }
        Box(
          Modifier.graphicsLayer {
            if (!motion) return@graphicsLayer
            val signedOffset =
              ((page - pagerState.currentPage) - pagerState.currentPageOffsetFraction).coerceIn(
                -1.5f,
                1.5f,
              )
            val absOffset = abs(signedOffset).coerceIn(0f, 1f)
            rotationZ = signedOffset * maxTiltDegrees * direction
            translationY = absOffset * neighborDrop.toPx()
            scaleX = 1f + (neighborScale - 1f) * absOffset
            scaleY = scaleX
            transformOrigin = TransformOrigin(0.5f, 0.9f)
          },
          propagateMinConstraints = true,
        ) {
          cardContent(page, items[page], isCentered)
        }
      }
    }
    if (showIndicator && items.size > 1) {
      Spacer(Modifier.height(8.dp))
      PagerIndicator(pagerState, items.size, motion, pageDescription)
    }
  }
}

/** Reads the current page here, so a page change does not recompose the pager. */
@Composable
private fun PagerIndicator(
  pagerState: PagerState,
  pageCount: Int,
  motion: Boolean,
  pageDescription: ((page: Int, pageCount: Int) -> String)?,
) {
  val scope = rememberCoroutineScope()
  ShelfPageIndicator(
    pageCount = pageCount,
    currentPage = pagerState.currentPage,
    onPageClick = { page ->
      scope.launch {
        if (motion) pagerState.animateScrollToPage(page) else pagerState.scrollToPage(page)
      }
    },
    pageDescription = pageDescription ?: { page: Int, count: Int -> "${page + 1} / $count" },
  )
}

/**
 * A pill for [currentPage] among dots for the other pages. More than eight pages show a window of
 * eight around the current one. Dots are tappable when [onPageClick] is given; their touch targets
 * are at least 48dp tall. [pageDescription] labels each page for accessibility and defaults to a
 * locale-neutral `"1 / 4"`; pass localised text (e.g. from string resources) in other languages.
 */
@Composable
fun ShelfPageIndicator(
  pageCount: Int,
  currentPage: Int,
  onPageClick: ((Int) -> Unit)? = null,
  pageDescription: (page: Int, pageCount: Int) -> String = { page, count -> "${page + 1} / $count" },
  modifier: Modifier = Modifier,
) {
  if (pageCount <= 0) return
  val position = pageDescription(currentPage, pageCount)
  val scrollState = rememberScrollState()
  Row(
    modifier =
      (if (onPageClick == null) modifier.semantics { contentDescription = position } else modifier)
        .horizontalScroll(scrollState),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    for (page in 0 until pageCount) {
      key(page) {
        PageDot(
          active = page == currentPage,
          interactive = onPageClick != null,
          modifier =
            if (onPageClick == null) {
              Modifier
            } else {
              Modifier.clip(CircleShape)
                .clickable { onPageClick(page) }
                .semantics {
                  contentDescription = pageDescription(page, pageCount)
                  selected = page == currentPage
                }
            },
        )
      }
    }
  }
}

@Composable
private fun PageDot(active: Boolean, interactive: Boolean, modifier: Modifier = Modifier) {
  val motion = animationsEnabled()
  val width =
    animateDpAsState(
      targetValue = if (active) 20.dp else 7.dp,
      animationSpec = AppMotion.spatialOrSnap(motion, fast = true),
    )
  val color =
    animateColorAsState(
      targetValue =
        if (active) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline,
      animationSpec = AppMotion.effectsOrSnap(motion, fast = true),
    )
  // Interactive dots keep a 48dp tall, >=20dp wide touch target so 10-14 cards fit cleanly.
  Box(
    modifier
      .heightIn(min = if (interactive) 48.dp else 32.dp)
      .widthIn(min = 20.dp)
      .padding(horizontal = 3.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      Modifier.layout { measurable, _ ->
          val dotWidth = width.value.roundToPx().coerceAtLeast(0)
          val dot = measurable.measure(Constraints.fixed(dotWidth, 7.dp.roundToPx()))
          layout(dot.width, dot.height) { dot.place(0, 0) }
        }
        .drawBehind {
          drawRoundRect(color.value, cornerRadius = CornerRadius(size.height / 2f))
        }
    )
  }
}

@Composable
private fun ShelfPagerSamples() {
  ShelfPager(
    items = listOf("Reading", "Movement", "Practice"),
    modifier = Modifier.padding(vertical = 24.dp),
    pagerState = rememberPagerState(initialPage = 1) { 3 },
  ) { _, title, isCentered ->
    Card(
      modifier = Modifier.fillMaxWidth().height(160.dp),
      colors =
        CardDefaults.cardColors(
          containerColor =
            if (isCentered) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer
        ),
    ) {
      Text(title, Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge)
    }
  }
}

@Preview(name = "Shelf pager light", showBackground = true)
@Composable
private fun ShelfPagerLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) { ShelfPagerSamples() }
}

@Preview(name = "Shelf pager dark", showBackground = true)
@Composable
private fun ShelfPagerDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) { ShelfPagerSamples() }
}
