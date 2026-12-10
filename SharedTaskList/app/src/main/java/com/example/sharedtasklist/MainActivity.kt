package com.example.sharedtasklist

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.sharedtasklist.databinding.ActivityMainBinding
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: TaskAdapter

    private val collectionName = "tasks_2026"

    // Termín vybraný uživatelem (0 = žádný). Použije se při přidání úkolu.
    private var selectedDeadline: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = Firebase.firestore

        // Nastavení adapteru
        adapter = TaskAdapter(
            tasks = emptyList(),
            onChecked = { task -> toggleCompleted(task) },
            onDelete = { task -> deleteTask(task) }
        )

        binding.recyclerViewTasks.adapter = adapter
        binding.recyclerViewTasks.layoutManager = LinearLayoutManager(this)

        // Otevře kalendář pro výběr termínu
        binding.buttonDeadline.setOnClickListener {
            showDatePicker()
        }

        // Přidání úkolu
        binding.buttonAdd.setOnClickListener {
            val title = binding.inputTask.text.toString().trim()
            if (title.isNotEmpty()) {
                addTask(title, selectedDeadline)
                binding.inputTask.text.clear()

                // Po přidání vrátíme výběr termínu do výchozího stavu
                selectedDeadline = 0L
                binding.buttonDeadline.text = "Vybrat termín"
            }
        }

        // Realtime sledování Firestore
        listenForTasks()
    }

    // Uloží nový úkol i s termínem do Firestore
    private fun addTask(title: String, deadline: Long) {
        val task = Task(title = title, completed = false, deadline = deadline)
        db.collection(collectionName).add(task)
    }

    // Zobrazí dialog s kalendářem a uloží vybrané datum
    private fun showDatePicker() {
        val today = Calendar.getInstance()

        DatePickerDialog(
            this,
            // Zavolá se po potvrzení data (month je číslovaný od 0!)
            { _, year, month, day ->
                val picked = Calendar.getInstance()
                // Nastavíme vybrané datum na půlnoc, ať je čas vždy stejný
                picked.set(year, month, day, 0, 0, 0)
                picked.set(Calendar.MILLISECOND, 0)
                selectedDeadline = picked.timeInMillis

                // Vybrané datum vypíšeme přímo na tlačítko
                val format = SimpleDateFormat("d. M. yyyy", Locale("cs", "CZ"))
                binding.buttonDeadline.text = format.format(selectedDeadline)
            },
            // Dialog se otevře na dnešním datu
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH),
            today.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun toggleCompleted(task: Task) {
        // Vyhledá v databázi všechny dokumenty, které mají stejné title jako kliknutý úkol
        db.collection(collectionName)
            .whereEqualTo("title", task.title)
            .get()
            .addOnSuccessListener { docs ->
                // Pro každý nalezený dokument změní hodnotu "completed" na opačnou
                for (doc in docs) {
                    db.collection(collectionName)
                        .document(doc.id)
                        .update("completed", !task.completed)
                }
            }
    }

    private fun deleteTask(task: Task) {
        db.collection(collectionName)
            .whereEqualTo("title", task.title)
            .get()
            .addOnSuccessListener { docs ->
                for (doc in docs) {
                    db.collection(collectionName)
                        .document(doc.id)
                        .delete()
                }
            }
    }

    private fun listenForTasks() {
        db.collection(collectionName)
            // Sleduje kolekci v reálném čase
            .addSnapshotListener { snapshots, _ ->
                // Převede dokumenty z Firestore na seznam objektů Task
                val taskList = snapshots?.toObjects(Task::class.java) ?: emptyList()
                // Aktualizuje RecyclerView novým seznamem úkolů
                adapter.submitList(taskList)
            }
    }
}