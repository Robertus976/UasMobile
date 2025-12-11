package com.example.uasmobile

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: EventAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var swipeRefresh: SwipeRefreshLayout

    // Variabel untuk menyimpan semua data asli (Backup untuk fitur Search)
    private var allEventsList: List<Event> = emptyList()

    companion object {
        private const val TAG = "MainActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Inisialisasi View
        progressBar = findViewById(R.id.progressBar)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val fabAdd = findViewById<ExtendedFloatingActionButton>(R.id.fabAdd)
        val btnStats = findViewById<ImageView>(R.id.btnStats)
        val searchView = findViewById<androidx.appcompat.widget.SearchView>(R.id.searchView)

        // Setup RecyclerView
        adapter = EventAdapter(mutableListOf(),
            onEventClick = { event ->
                // Klik Item -> Edit Event
                showFormDialog(event)
            },
            onEventLongClick = { event ->
                // Tahan Lama -> Hapus Event
                showDeleteDialog(event)
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Load Data Awal
        fetchEvents()

        // --- LISTENERS ---

        // 1. Refresh Data (Swipe Down)
        swipeRefresh.setOnRefreshListener { fetchEvents() }

        // 2. Tambah Event Baru (FAB)
        fabAdd.setOnClickListener { showFormDialog(null) }

        // 3. Lihat Statistik (Header Button)
        btnStats.setOnClickListener { fetchStatistics() }

        // 4. Pencarian Nama (Search View)
        searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterList(newText) // Filter real-time saat mengetik
                return true
            }
        })
    }

    // --- LOGIC: FETCH ALL DATA ---
    private fun fetchEvents() {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAllEvents()
                Log.d(TAG, "Fetch Events - Response Code: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val data = response.body()?.data ?: emptyList()

                    // Simpan ke variable global agar bisa dipakai searching
                    allEventsList = data

                    // Tampilkan ke layar
                    adapter.updateList(allEventsList)

                    if (data.isEmpty()) {
                        Toast.makeText(this@MainActivity, "Belum ada event", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Fetch Events Error: $errorBody")
                    Toast.makeText(this@MainActivity, "Gagal memuat data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Fetch Events Exception: ${e.message}", e)
                Toast.makeText(this@MainActivity, "Error Jaringan: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
                swipeRefresh.isRefreshing = false
            }
        }
    }

    // --- LOGIC: LOCAL SEARCH (FILTER) ---
    private fun filterList(query: String?) {
        if (query.isNullOrEmpty()) {
            // Jika query kosong, tampilkan semua data
            adapter.updateList(allEventsList)
        } else {
            val filteredList = allEventsList.filter { event ->
                event.title.lowercase(Locale.ROOT).contains(query.lowercase(Locale.ROOT))
            }
            adapter.updateList(filteredList)
        }
    }

    // --- LOGIC: CREATE / UPDATE FORM ---
    private fun showFormDialog(event: Event?) {
        val dialog = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_form_event, null)

        val etTitle = view.findViewById<EditText>(R.id.etTitle)
        val etDate = view.findViewById<EditText>(R.id.etDate)
        val etTime = view.findViewById<EditText>(R.id.etTime)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)
        val etDesc = view.findViewById<EditText>(R.id.etDescription)
        val spStatus = view.findViewById<Spinner>(R.id.spStatus)
        val btnSave = view.findViewById<Button>(R.id.btnSave)
        val tvTitle = view.findViewById<TextView>(R.id.tvFormTitle)

        // Setup Spinner
        val statuses = arrayOf("upcoming", "ongoing", "completed", "cancelled")
        val adapterSpinner = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses)
        adapterSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = adapterSpinner

        // DATE PICKER (Kalender)
        etDate.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                // Format YYYY-MM-DD
                etDate.setText(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        // TIME PICKER (Jam)
        etTime.setOnClickListener {
            val c = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                // Format HH:MM:00
                etTime.setText(String.format(Locale.US, "%02d:%02d:00", hour, minute))
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show()
        }

        // Isi Data jika mode EDIT
        if (event != null) {
            tvTitle.text = "Edit Event"
            btnSave.text = "UPDATE"
            etTitle.setText(event.title)
            etDate.setText(event.date)
            etTime.setText(event.time)
            etLocation.setText(event.location)
            etDesc.setText(event.description ?: "")
            val statusIndex = statuses.indexOf(event.status)
            if (statusIndex >= 0) spStatus.setSelection(statusIndex)
        } else {
            tvTitle.text = "Buat Event Baru"
            btnSave.text = "SIMPAN"
        }

        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val date = etDate.text.toString().trim()
            val time = etTime.text.toString().trim()
            val location = etLocation.text.toString().trim()

            if (title.isEmpty() || date.isEmpty() || time.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Mohon lengkapi field wajib!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newEvent = Event(
                id = event?.id,
                title = title,
                date = date,
                time = time,
                location = location,
                description = etDesc.text.toString().trim(),
                capacity = "100", // Default
                status = spStatus.selectedItem.toString()
            )

            if (event == null) {
                createEvent(newEvent)
            } else {
                updateEvent(event.id!!, newEvent)
            }
            dialog.dismiss()
        }
        dialog.setContentView(view)
        dialog.show()
    }

    // --- API CALLS ---

    private fun createEvent(event: Event) {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                Log.d(TAG, "Creating Event: $event")
                val response = RetrofitClient.instance.createEvent(event)
                Log.d(TAG, "Create Response Code: ${response.code()}")

                if (response.isSuccessful) {
                    Toast.makeText(this@MainActivity, "✅ Berhasil dibuat!", Toast.LENGTH_SHORT).show()
                    fetchEvents() // Refresh otomatis
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Create Error: $errorBody")
                    Toast.makeText(this@MainActivity, "❌ Gagal: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Create Exception: ${e.message}", e)
                Toast.makeText(this@MainActivity, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun updateEvent(id: String, event: Event) {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                Log.d(TAG, "Updating Event ID: $id")
                Log.d(TAG, "Update Data: $event")

                val response = RetrofitClient.instance.updateEvent(id, event)
                Log.d(TAG, "Update Response Code: ${response.code()}")

                if (response.isSuccessful) {
                    val body = response.body()
                    Log.d(TAG, "Update Success: ${body?.message}")
                    Toast.makeText(this@MainActivity, "✅ Berhasil diupdate!", Toast.LENGTH_SHORT).show()
                    fetchEvents() // Refresh otomatis
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Update Error Body: $errorBody")
                    Toast.makeText(this@MainActivity, "❌ Gagal update: ${response.code()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Update Exception: ${e.message}", e)
                Toast.makeText(this@MainActivity, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun showDeleteDialog(event: Event) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Event?")
            .setMessage("Yakin ingin menghapus '${event.title}'?")
            .setPositiveButton("Hapus") { _, _ ->
                deleteEvent(event.id!!)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteEvent(id: String) {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                Log.d(TAG, "Deleting Event ID: $id")

                val response = RetrofitClient.instance.deleteEvent(id)
                Log.d(TAG, "Delete Response Code: ${response.code()}")

                if (response.isSuccessful) {
                    val body = response.body()
                    Log.d(TAG, "Delete Success: ${body?.message}")
                    Toast.makeText(this@MainActivity, "✅ Event dihapus!", Toast.LENGTH_SHORT).show()
                    fetchEvents() // Refresh otomatis
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e(TAG, "Delete Error Body: $errorBody")
                    Toast.makeText(this@MainActivity, "❌ Gagal hapus: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Delete Exception: ${e.message}", e)
                Toast.makeText(this@MainActivity, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun fetchStatistics() {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getStatistics()
                if (response.isSuccessful) {
                    val stats = response.body()?.data
                    if (stats != null) showStatsDialog(stats)
                } else {
                    Toast.makeText(this@MainActivity, "Gagal ambil statistik", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun showStatsDialog(stats: StatsData) {
        val msg = """
            📅 Total Event: ${stats.total}
            
            🔵 Upcoming: ${stats.upcoming}
            🟢 Ongoing: ${stats.ongoing}
            ⚪ Completed: ${stats.completed}
            🔴 Cancelled: ${stats.cancelled}
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("Statistik Event")
            .setMessage(msg)
            .setPositiveButton("Tutup", null)
            .show()
    }
}