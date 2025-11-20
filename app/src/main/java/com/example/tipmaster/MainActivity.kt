package com.example.tipmaster

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.example.tipmaster.databinding.ActivityMainBinding
import kotlin.math.ceil

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    // Переменные для хранения состояния
    private var currentTipPercent = 15
    private var previousTotalAmount = 0f

    // Цвета для анимации
    private val colorSad by lazy { getColor(R.color.md_theme_error) }
    private val colorNeutral by lazy { getColor(R.color.md_theme_tertiary) }
    private val colorHappy by lazy { getColor(R.color.md_theme_primary) }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash Screen должен быть установлен ДО setContentView
        installSplashScreen()

        super.onCreate(savedInstanceState)

        // Edge-to-Edge
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViews()
        calculate()
    }

    private fun setupViews() {
        // Слушатель для поля ввода суммы
        binding.etBaseAmount.doAfterTextChanged {
            calculate()
        }

        // Слушатель для ChipGroup (проценты чаевых)
        binding.chipGroupTips.setOnCheckedStateChangeListener { group, checkedIds ->
            when (checkedIds.firstOrNull()) {
                binding.chipGroupTips.getChildAt(0).id -> currentTipPercent = 10
                binding.chipGroupTips.getChildAt(1).id -> currentTipPercent = 15
                binding.chipGroupTips.getChildAt(2).id -> currentTipPercent = 20
            }
            calculate()
        }

        // Слушатель для Slider (количество человек)
        binding.sliderSplit.addOnChangeListener { _, value, _ ->
            binding.tvSplitLabel.text =
                resources.getString(R.string.split_count_format, value.toInt())
            calculate()
        }

        // FAB для分享 результатов
        binding.fabShare.setOnClickListener {
            shareResults()
        }

        // Устанавливаем начальный выбор (15%)
        binding.chipGroupTips.check(binding.chipGroupTips.getChildAt(1).id)
    }

    private fun calculate() {
        val baseAmount = binding.etBaseAmount.text.toString().toDoubleOrNull() ?: 0.0
        val splitCount = binding.sliderSplit.value.toInt()

        if (baseAmount <= 0) {
            resetToZero()
            return
        }

        val tipAmount = baseAmount * currentTipPercent / 100
        val totalPerPerson = (baseAmount + tipAmount) / splitCount
        val roundedTotal = ceil(totalPerPerson * 100) / 100 // Округление вверх

        // Анимация текста
        animateText(binding.tvTotalAmount, previousTotalAmount, roundedTotal.toFloat())
        previousTotalAmount = roundedTotal.toFloat()

        // Анимация цвета в зависимости от щедрости
        animateColor(currentTipPercent)
    }

    private fun resetToZero() {
        binding.tvTotalAmount.text = "0 ₽"
        previousTotalAmount = 0f
        animateColor(0) // Сбрасываем цвет
    }

    private fun animateColor(tipPercent: Int) {
        val targetColor = when {
            tipPercent >= 20 -> colorHappy
            tipPercent >= 15 -> colorNeutral
            else -> colorSad
        }

        val currentColor = binding.iconHeader.imageTintList?.defaultColor ?: colorSad

        // Анимируем только если цвет действительно изменился
        if (currentColor != targetColor) {
            val colorAnimation = ValueAnimator.ofObject(ArgbEvaluator(), currentColor, targetColor)
            colorAnimation.duration = 500
            colorAnimation.addUpdateListener { animator ->
                val animatedColor = animator.animatedValue as Int
                binding.iconHeader.setColorFilter(animatedColor)
                // Можно также анимировать карточку, но осторожно с контрастом текста
                // binding.cardResult.setCardBackgroundColor(animatedColor)
            }
            colorAnimation.start()
        }
    }

    private fun animateText(view: androidx.appcompat.widget.AppCompatTextView, startValue: Float, endValue: Float) {
        val animator = ValueAnimator.ofFloat(startValue, endValue)
        animator.duration = 500
        animator.addUpdateListener { animation ->
            val value = animation.animatedValue as Float
            view.text = "%.2f ₽".format(value)
        }
        animator.start()
    }

    private fun shareResults() {
        val baseAmount = binding.etBaseAmount.text.toString().toDoubleOrNull() ?: 0.0
        val totalPerPerson = binding.tvTotalAmount.text

        if (baseAmount > 0) {
            val shareText = "Я использовал Tip Master!\n" +
                    "Сумма чека: ${baseAmount}₽\n" +
                    "Чаевые: ${currentTipPercent}%\n" +
                    "Делим на: ${binding.sliderSplit.value.toInt()} чел.\n" +
                    "Итого с человека: $totalPerPerson"

            val shareIntent = android.content.Intent().apply {
                action = android.content.Intent.ACTION_SEND
                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                type = "text/plain"
            }

            startActivity(android.content.Intent.createChooser(shareIntent, "Поделиться результатом"))
        } else {
            Toast.makeText(this, "Введите сумму чека", Toast.LENGTH_SHORT).show()
        }
    }
}