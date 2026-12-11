package com.carlos.finas.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.carlos.finas.DatabaseHelper
import com.carlos.finas.databinding.ActivityImportarSqlBinding
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

class ImportarSQLActivity : AppCompatActivity() {

    private lateinit var binding: ActivityImportarSqlBinding
    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityImportarSqlBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DatabaseHelper(this)

        binding.btnImportar.setOnClickListener {
            startImportFilePicker()
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun startImportFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/octet-stream"))
        }
        importLauncher.launch(intent)
    }

    private val importLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        val sqlContent = readSqlContent(inputStream)
                        val resultado = dbHelper.executeSqlScript(sqlContent)

                        runOnUiThread {
                            if (resultado.sucesso) {
                                Toast.makeText(this, "Importação concluída: ${resultado.linhasExecutadas} comando(s) executado(s)", Toast.LENGTH_LONG).show()
                                finish()
                            } else {
                                Toast.makeText(this, "Erro na importação: ${resultado.erro}", Toast.LENGTH_LONG).show()
                            }
                        }
                    } ?: run {
                        runOnUiThread {
                            Toast.makeText(this, "Erro ao abrir o arquivo SQL", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        Toast.makeText(this, "Erro ao importar: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                    Log.e("ImportarSQLActivity", "Erro ao processar Uri: $uri, ${e.message}", e)
                }
            } ?: run {
                runOnUiThread {
                    Toast.makeText(this, "Nenhum arquivo selecionado", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            runOnUiThread {
                Toast.makeText(this, "Importação cancelada", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun readSqlContent(inputStream: java.io.InputStream): String {
        val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8))
        val sb = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            sb.append(line).append("\n")
        }
        return sb.toString()
    }
}