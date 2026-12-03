package com.example.imagetoapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.imagetoapp.databinding.ActivityMainBinding
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
class MainActivity : AppCompatActivity() {

    // ViewBinding pro bezpečný přístup k prvkům z activity_main.xml
    private lateinit var binding: ActivityMainBinding

    // aby každé kliknutí na "Otočit" otočilo aktuální stav (ne pořád originál).
    // Typ Bitmap? znamená "může být null" - na začátku žádný obrázek není.
    private var currentBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Propojení XML layoutu s aktivitou (MUSÍ být první, než sáhneme na binding)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { selectedUri ->
                loadImage(selectedUri)
            }
        }

        binding.btnTakeImage.setOnClickListener {
            getContent.launch("image/*")
        }

        binding.btnRotate.setOnClickListener {
            rotateImage()
        }

        // Kliknutí na "Přidat text" (teď už až po inicializaci bindingu)
        binding.btnAddText.setOnClickListener {
            addText()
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
        binding.btnAddText.isEnabled = true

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
    /**
     * Vykreslí text z políčka do spodní části obrázku.
     * Dlouhý text se zalomí na více řádků, aby nepřesahoval okraje.
     */
    private fun addText() {
        val bitmap = currentBitmap ?: return

        val text = binding.etText.text.toString().trim()
        if (text.isEmpty()) return

        // Měnitelná kopie, do které můžeme kreslit
        val mutable = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)

        // Velikost písma odvodíme od šířky obrázku
        val textSize = mutable.width / 12f

        // TextPaint je Paint určený pro práci s textem (StaticLayout ho potřebuje)
        val textPaint = TextPaint().apply {
            isAntiAlias = true
            this.textSize = textSize
            isFakeBoldText = true
        }

        // Maximální šířka textu = 90 % šířky obrázku (po stranách zůstane malý okraj)
        val maxWidth = (mutable.width * 0.9f).toInt()

        // StaticLayout rozdělí text na řádky tak, aby žádný nebyl širší než maxWidth.
        // ALIGN_CENTER vycentruje každý řádek.
        // Vytváříme ho v malé pomocné funkci, abychom ho mohli použít dvakrát (obrys + výplň).
        fun buildLayout(): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, textPaint, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()

        // Pozice bloku textu: vodorovně na střed, spodní hrana 5 % nad spodním okrajem.
        // Výšku bloku známe z layoutu (height), takže víme, kam až text sahá.
        val layoutForSize = buildLayout()
        val left = (mutable.width - maxWidth) / 2f
        // maxOf(0f, ...) zajistí, že se text při hodně řádcích nedostane nad horní okraj
        val top = maxOf(0f, mutable.height * 0.95f - layoutForSize.height)

        // 1) Černý obrys (STROKE)
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = textSize / 8f
        textPaint.color = Color.BLACK
        canvas.save()                      // zapamatujeme si stav plátna
        canvas.translate(left, top)        // posuneme "počátek" kreslení na místo textu
        buildLayout().draw(canvas)         // nakreslí všechny řádky
        canvas.restore()                   // vrátíme plátno do původního stavu

        // 2) Bílá výplň (FILL)
        textPaint.style = Paint.Style.FILL
        textPaint.color = Color.WHITE
        canvas.save()
        canvas.translate(left, top)
        buildLayout().draw(canvas)
        canvas.restore()

        currentBitmap = mutable
        binding.ivImage.setImageBitmap(mutable)
        binding.etText.text.clear()
        }
    }
