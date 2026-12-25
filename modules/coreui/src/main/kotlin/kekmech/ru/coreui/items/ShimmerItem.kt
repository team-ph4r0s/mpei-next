package kekmech.ru.coreui.items

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.View
import androidx.annotation.LayoutRes
import androidx.recyclerview.widget.RecyclerView
import kekmech.ru.lib_adapter.AdapterItem
import kekmech.ru.lib_adapter.BaseItemBinder

public open class ShimmerItem(@LayoutRes public val id: Int)

public open class ShimmerAdapterItem(@LayoutRes layoutId: Int) : AdapterItem<ShimmerViewHolder, ShimmerItem>(
    isType = { it is ShimmerItem && it.id == layoutId },
    layoutRes = layoutId,
    viewHolderGenerator = ::ShimmerViewHolder,
    itemBinder = object : BaseItemBinder<ShimmerViewHolder, ShimmerItem>() {

        override fun bind(vh: ShimmerViewHolder, model: ShimmerItem, position: Int) {
            vh.startShimmer()
        }
    },
    areItemsTheSame = { a, b -> a.id == b.id }
)

public class ShimmerViewHolder(
    itemView: View,
) : RecyclerView.ViewHolder(itemView) {

    private var pulseAnimator: ObjectAnimator? = null
    private var isShimmerStarted: Boolean = false

    private val attachStateListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) {
            if (isShimmerStarted) {
                startPulseAnimator()
            }
        }

        override fun onViewDetachedFromWindow(view: View) {
            stopPulseAnimator()
        }
    }

    init {
        itemView.addOnAttachStateChangeListener(attachStateListener)
    }

    public fun startShimmer() {
        isShimmerStarted = true
        if (itemView.isAttachedToWindow) {
            startPulseAnimator()
        }
    }

    public fun stopShimmer() {
        isShimmerStarted = false
        stopPulseAnimator()
    }

    private fun startPulseAnimator() {
        val animator = pulseAnimator ?: ObjectAnimator.ofFloat(
            itemView,
            View.ALPHA,
            SHIMMER_ALPHA_MAX,
            SHIMMER_ALPHA_MIN,
        ).apply {
            duration = SHIMMER_DURATION_MS
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            pulseAnimator = this
        }
        if (!animator.isRunning) {
            animator.start()
        }
    }

    private fun stopPulseAnimator() {
        pulseAnimator?.cancel()
        itemView.alpha = SHIMMER_ALPHA_MAX
    }

    private companion object {
        const val SHIMMER_ALPHA_MIN = 0.4f
        const val SHIMMER_ALPHA_MAX = 1.0f
        const val SHIMMER_DURATION_MS = 700L
    }
}
