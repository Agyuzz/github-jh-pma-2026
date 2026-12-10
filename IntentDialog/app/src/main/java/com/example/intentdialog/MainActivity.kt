package com.example.intentdialog


import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.intentdialog.databinding.ActivityMainBinding
import android.content.ActivityNotFoundException
import android.widget.Toast

class MainActivity : AppCompatActivity() {

    // ViewBinding pro bezpečný přístup k prvkům z activity_main.xml
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ------------------------------------------------------------------
        // 1. POTVRZOVACÍ ALERTDIALOG + OTEVŘENÍ WEBU (Intent.ACTION_VIEW)
        // ------------------------------------------------------------------
        binding.btnOpenWeb.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Otevřít prohlížeč?")
                .setMessage("Opravdu chcete opustit aplikaci a přejít na web Android Developers?")
                .setPositiveButton("Ano") { _, _ ->
                    // Implicitní intent – systému jen předáme akci a URL adresu.
                    // Android sám vybere výchozí prohlížeč.
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://developer.android.com"))
                    startActivity(intent)
                }
                // Pokud jako listener předáme null, dialog se po kliknutí jen zavře
                .setNegativeButton("Zrušit", null)
                .show()
        }

        // ------------------------------------------------------------------
        // 2. VÝBĚROVÝ ALERTDIALOG + ČÍSELNÍK (Intent.ACTION_DIAL)
        // ------------------------------------------------------------------
        binding.btnDial.setOnClickListener {
            // Pole s popisky pro uživatele a odpovídající telefonní čísla
            val contacts = arrayOf("Tísňová linka (112)", "Informace (1188)", "Testovací číslo")
            val numbers = arrayOf("112", "1188", "+420123456789")

            AlertDialog.Builder(this)
                .setTitle("Komu chceš zavolat?")
                .setItems(contacts) { _, which ->
                    // Parametr 'which' obsahuje index položky, na kterou uživatel klikl (0, 1 nebo 2)
                    val selectedNumber = numbers[which]

                    // ACTION_DIAL pouze otevře číselník s předvyplněným číslem (hovor sám nespustí),
                    // proto nevyžaduje žádné oprávnění v AndroidManifest.xml
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$selectedNumber"))
                    startActivity(intent)
                }
                .setNegativeButton("Zavřít", null)
                .show()
        }

        // ------------------------------------------------------------------
        // 3. INFORMAČNÍ ALERTDIALOG + SDÍLENÍ TEXTU (Intent.ACTION_SEND)
        // ------------------------------------------------------------------
        binding.btnShare.setOnClickListener {
            // Načteme text z EditTextu a odstraníme případné mezery na začátku/konci
            val message = binding.etMessage.text.toString().trim()

            // Pokud je pole prázdné, upozorníme uživatele informačním dialogem
            if (message.isEmpty()) {
                AlertDialog.Builder(this)
                    .setTitle("Prázdná zpráva")
                    .setMessage("Nejdřív napiš nějaký text, který chceš sdílet.")
                    .setPositiveButton("OK", null)
                    .show()
                return@setOnClickListener
            }

            // Vytvoříme implicitní intent pro sdílení prostého textu
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }

            // Intent.createChooser zajistí, že se uživateli vždy zobrazí výběr aplikací
            val chooser = Intent.createChooser(sendIntent, "Sdílet zprávu přes:")
            startActivity(chooser)
        }
        // ------------------------------------------------------------------
        // 4. ROZŠÍŘENÍ: OTEVŘENÍ MAPY (geo:0,0?q=...)
        // ------------------------------------------------------------------
        binding.btnMap.setOnClickListener {
            val place = "Liberec"

            // geo:0,0?q=... říká mapové aplikaci, co má vyhledat a zobrazit.
            // Uri.encode ošetří mezery a diakritiku v názvu místa.
            val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(place)}"))

            try {
                startActivity(mapIntent)
            } catch (e: ActivityNotFoundException) {
                // Např. na emulátoru bez mapové aplikace
                Toast.makeText(this, "Není nainstalována žádná mapová aplikace", Toast.LENGTH_SHORT).show()
            }
        }

        // ------------------------------------------------------------------
        // 5. ROZŠÍŘENÍ: ODESLÁNÍ E-MAILU S PŘEDVYPLNĚNÝM PŘEDMĚTEM
        // ------------------------------------------------------------------
        binding.btnEmail.setOnClickListener {
            // ACTION_SENDTO + mailto: zajistí, že se nabídnou jen e-mailové klienty
            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:nekdo@example.com")
                putExtra(Intent.EXTRA_SUBJECT, "Zpráva z mé Android aplikace")
            }

            try {
                startActivity(emailIntent)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(this, "Není nainstalován žádný e-mailový klient", Toast.LENGTH_SHORT).show()
            }
        }
    }
}