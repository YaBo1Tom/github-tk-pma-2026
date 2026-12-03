package com.example.a010_asharedtasklist

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.a010_asharedtasklist.databinding.ActivityMainBinding
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: TaskAdapter

    // předchozí stav seznamu pro detekci změn
    private var previousTasks: List<Task> = emptyList()

    private val collectionName = "tasks_2026"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = Firebase.firestore

        createNotificationChannel()
        requestNotificationPermission()

        adapter = TaskAdapter(
            tasks = emptyList(),
            onChecked = { task -> toggleCompleted(task) },
            onDelete = { task -> deleteTask(task) }
        )
        binding.recyclerViewTasks.adapter = adapter
        binding.recyclerViewTasks.layoutManager = LinearLayoutManager(this)

        binding.spinnerPriority.adapter = ArrayAdapter.createFromResource(
            this, R.array.priorities, android.R.layout.simple_spinner_dropdown_item
        )
        binding.spinnerPriority.setSelection(1) // výchozí: střední

        binding.buttonAdd.setOnClickListener {
            val title = binding.inputTask.text.toString().trim()
            if (title.isNotEmpty()) {
                addTask(title, binding.spinnerPriority.selectedItemPosition + 1)
                binding.inputTask.text.clear()
            }
        }

        listenForTasks()
    }

    // CREATE
    private fun addTask(title: String, priority: Int) {
        db.collection(collectionName).add(Task(title = title, completed = false, priority = priority))
    }

    // UPDATE – změní "completed" u všech dokumentů se stejným title
    private fun toggleCompleted(task: Task) {
        db.collection(collectionName)
            .whereEqualTo("title", task.title)
            .get()
            .addOnSuccessListener { docs ->
                for (doc in docs) {
                    db.collection(collectionName).document(doc.id)
                        .update("completed", !task.completed)
                }
            }
    }

    // DELETE
    private fun deleteTask(task: Task) {
        db.collection(collectionName)
            .whereEqualTo("title", task.title)
            .get()
            .addOnSuccessListener { docs ->
                for (doc in docs) {
                    db.collection(collectionName).document(doc.id).delete()
                }
            }
    }

    // READ – realtime posluchač
    private fun listenForTasks() {
        db.collection(collectionName)
            .addSnapshotListener { snapshots, _ ->
                val taskList = snapshots?.toObjects(Task::class.java) ?: emptyList()
                // Detekce nově dokončených úkolů -> notifikace
                detectChanges(previousTasks, taskList)
                previousTasks = taskList

                // Nejvyšší priorita nahoře (řazení na klientu – staré dokumenty bez pole priority se neztratí)
                adapter.submitList(taskList.sortedByDescending { it.priority })
            }
    }

    // Notifikační kanál existuje až od Androidu O (API 26)
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "tasks_channel",
                "Task Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    // Od Androidu 13 (API 33) je nutné povolení pro notifikace
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001
            )
        }
    }

    private fun showNotification(title: String, message: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ActivityCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val builder = NotificationCompat.Builder(this, "tasks_channel")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        NotificationManagerCompat.from(this)
            .notify(System.currentTimeMillis().toInt(), builder.build())
    }

    // Porovná starý a nový seznam a zjistí, zda byl některý úkol nově dokončen
    private fun detectChanges(oldList: List<Task>, newList: List<Task>) {
        newList.forEach { newTask ->
            val oldTask = oldList.find { it.title == newTask.title }
            if (oldTask != null && !oldTask.completed && newTask.completed) {
                showNotification(
                    "Úkol dokončen",
                    "Úkol „${newTask.title}“ byl označen jako hotový."
                )
            }
        }
    }
}
