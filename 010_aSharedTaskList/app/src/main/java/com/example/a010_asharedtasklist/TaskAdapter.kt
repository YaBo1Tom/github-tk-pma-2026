package com.example.a010_asharedtasklist

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.a010_asharedtasklist.databinding.ItemTaskBinding

// Adapter obsluhuje zobrazení seznamu úkolů v RecyclerView.
class TaskAdapter(
    private var tasks: List<Task>,
    private val onChecked: (Task) -> Unit,  // kliknutí na checkbox
    private val onDelete: (Task) -> Unit    // kliknutí na ikonu smazání
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    inner class TaskViewHolder(val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]

        holder.binding.textTitle.text = task.title

        // Priorita – text a barva
        val (label, color) = when (task.priority) {
            1 -> "NÍZKÁ" to 0xFF2E7D32.toInt()
            3 -> "VYSOKÁ" to 0xFFC62828.toInt()
            else -> "STŘEDNÍ" to 0xFFEF6C00.toInt()
        }
        holder.binding.textPriority.text = label
        holder.binding.textPriority.setTextColor(color)

        // Odpojíme starý listener, aby se nespustil při programové změně
        holder.binding.checkCompleted.setOnCheckedChangeListener(null)
        holder.binding.checkCompleted.isChecked = task.completed
        holder.binding.checkCompleted.setOnCheckedChangeListener { _, _ ->
            onChecked(task)
        }

        holder.binding.imageDelete.setOnClickListener {
            onDelete(task)
        }
    }

    override fun getItemCount() = tasks.size

    fun submitList(newList: List<Task>) {
        tasks = newList
        notifyDataSetChanged()
    }
}
