package kekmech.ru.mpeiapp.deeplink

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import kekmech.ru.mpeiapp.MainActivity
import java.util.Locale

class DeeplinkActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val deeplink = intent?.data
        val scheme = deeplink?.scheme?.lowercase(Locale.ROOT)
        if (deeplink != null && scheme in ALLOWED_SCHEMES) {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    data = deeplink
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
            )
        }
        finish()
    }

    private companion object {
        val ALLOWED_SCHEMES = setOf("mpeix", "mpeihub")
    }
}
