package com.example.imagetoapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.imagetoapp.databinding.ActivityMainBinding
class MainActivity : AppCompatActivity() {

    // ViewBinding pro bezpečný přístup k prvkům z activity_main.xml
    private lateinit var binding: ActivityMainBinding

    // aby každé kliknutí na "Otočit" otočilo aktuální stav (ne pořád originál).
    // Typ Bitmap? znamená "může být null" - na začátku žádný obrázek není.
    private var currentBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Propojení XML layoutu s aktivitou
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Registrace "spouštěče", který otevře systémový výběr obsahu a počká na výsledek.
        // ActivityResultContracts.GetContent() vrátí Uri (adresu) vybraného souboru,
        // nebo null, pokud uživatel výběr zruší.
        val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { selectedUri ->
                // místo setImageURI voláme naši funkci, která z Uri udělá Bitmap,
                // zapamatuje si ji a povolí tlačítko "Otočit"
                loadImage(selectedUri)
            }
        }

        // Reakce na kliknutí na tlačítko "Vybrat obrázek"
        binding.btnTakeImage.setOnClickListener {
            // Spustí systémový výběr souborů s filtrem "image/*" (zobrazí pouze obrázky)
            getContent.launch("image/*")
        }
        // reakce na kliknutí na "Otočit o 90°"
        binding.btnRotate.setOnClickListener {
            rotateImage()
        }
    }

    /*
    * načte obrázek z Uri do Bitmapy a zobrazí ho.
    * Bitmapu potřebujeme, protože ji (na rozdíl od setImageURI) můžeme upravovat.
    */
    private fun loadImage(uri: Uri) {
        // openInputStream() otevře "proud dat" souboru. Blok .use { } ho po načtení
        // sám zavře, takže nedojde k úniku prostředků.
        val bitmap = contentResolver.openInputStream(uri)?.use { stream ->
            // decodeStream přečte data a vytvoří z nich Bitmap (nebo null při chybě)
            BitmapFactory.decodeStream(stream)
        }

        // Když se načtení nepovedlo, nic neměníme
        if (bitmap == null) return

        currentBitmap = bitmap
        binding.ivImage.setImageBitmap(bitmap)

        // Teď už je co otáčet, tak tlačítko povolíme
        binding.btnRotate.isEnabled = true
    }

    /**
     * otočí aktuální bitmapu o 90° po směru hodinových ručiček.
     */
    private fun rotateImage() {
        // Když žádná bitmapa není, funkce skončí (?: return)
        val bitmap = currentBitmap ?: return

        // Matrix je matematický popis transformace (otočení, zvětšení, posun...).
        // postRotate(90f) = otočení o 90 stupňů.
        val matrix = Matrix().apply { postRotate(90f) }

        // Vytvoří NOVOU bitmapu: výřez z původní (od 0,0 přes celou šířku a výšku)
        // s aplikovanou transformací. Poslední parametr true zapíná vyhlazování.
        val rotated = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
        )

        // Uložíme si otočenou verzi (příští otočení naváže na ni) a zobrazíme ji
        currentBitmap = rotated
        binding.ivImage.setImageBitmap(rotated)
    }
}
