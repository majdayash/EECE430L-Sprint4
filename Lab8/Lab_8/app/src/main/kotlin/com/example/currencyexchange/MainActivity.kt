package com.example.currencyexchange

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.coordinatorlayout.widget.CoordinatorLayout
import com.example.currencyexchange.api.ExchangeService
import com.example.currencyexchange.api.model.AuthResponse
import com.example.currencyexchange.api.model.ExchangeRates
import com.example.currencyexchange.api.model.LoginRequest
import com.example.currencyexchange.api.model.RegisterRequest
import com.example.currencyexchange.api.model.Transaction
import com.example.currencyexchange.api.model.TransactionResponse
import com.example.currencyexchange.api.model.Wallet
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : AppCompatActivity() {

    private lateinit var txtBuyUsdRate: TextView
    private lateinit var txtSellUsdRate: TextView
    private lateinit var fab: FloatingActionButton
    private lateinit var btnLogin: Button
    private lateinit var btnRegister: Button
    private lateinit var btnFundWallet: Button
    private lateinit var rootLayout: CoordinatorLayout

    private var token: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        txtBuyUsdRate = findViewById(R.id.txtBuyUsdRate)
        txtSellUsdRate = findViewById(R.id.txtSellUsdRate)
        fab = findViewById(R.id.fab)
        btnLogin = findViewById(R.id.btnLogin)
        btnRegister = findViewById(R.id.btnRegister)
        btnFundWallet = findViewById(R.id.btnFundWallet)
        rootLayout = findViewById(R.id.rootLayout)

        fab.setOnClickListener { showTransactionDialog() }
        btnLogin.setOnClickListener { showLoginDialog() }
        btnRegister.setOnClickListener { showRegisterDialog() }
        btnFundWallet.setOnClickListener { showFundWalletDialog() }

        fetchRates()
        updateAuthUI()
    }

    private fun updateAuthUI() {
        if (token != null) {
            btnLogin.visibility = View.GONE
            btnRegister.visibility = View.GONE
            fab.visibility = View.VISIBLE
            btnFundWallet.visibility = View.VISIBLE
        } else {
            btnLogin.visibility = View.VISIBLE
            btnRegister.visibility = View.VISIBLE
            fab.visibility = View.GONE
            btnFundWallet.visibility = View.GONE
        }
    }

    private fun fetchRates() {
        ExchangeService.instance.getExchangeRate().enqueue(object : Callback<ExchangeRates> {
            override fun onResponse(call: Call<ExchangeRates>, response: Response<ExchangeRates>) {
                if (response.isSuccessful) {
                    val rates = response.body()!!
                    txtBuyUsdRate.text = rates.usdToLbp.toString()
                    txtSellUsdRate.text = rates.lbpToUsd.toString()
                }
            }

            override fun onFailure(call: Call<ExchangeRates>, t: Throwable) {
                txtBuyUsdRate.text = "N/A"
                txtSellUsdRate.text = "N/A"
            }
        })
    }

    private fun showLoginDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_login, null)
        AlertDialog.Builder(this)
            .setTitle("Login")
            .setView(dialogView)
            .setPositiveButton("Login") { _, _ ->
                val username = dialogView.findViewById<TextInputLayout>(R.id.txtInptUsername)
                    .editText?.text.toString()
                val password = dialogView.findViewById<TextInputLayout>(R.id.txtInptPassword)
                    .editText?.text.toString()
                if (username.isNotEmpty() && password.isNotEmpty()) {
                    login(username, password)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRegisterDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_login, null)
        AlertDialog.Builder(this)
            .setTitle("Register")
            .setView(dialogView)
            .setPositiveButton("Register") { _, _ ->
                val username = dialogView.findViewById<TextInputLayout>(R.id.txtInptUsername)
                    .editText?.text.toString()
                val password = dialogView.findViewById<TextInputLayout>(R.id.txtInptPassword)
                    .editText?.text.toString()
                if (username.isNotEmpty() && password.isNotEmpty()) {
                    register(username, password)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showFundWalletDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_wallet, null)
        AlertDialog.Builder(this)
            .setTitle("Fund Wallet")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val usdBalance = dialogView.findViewById<TextInputLayout>(R.id.txtInptUsdBalance)
                    .editText?.text.toString().toFloatOrNull()
                val lbpBalance = dialogView.findViewById<TextInputLayout>(R.id.txtInptLbpBalance)
                    .editText?.text.toString().toFloatOrNull()
                if (usdBalance != null && lbpBalance != null) {
                    fundWallet(Wallet(usdBalance, lbpBalance))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun login(username: String, password: String) {
        ExchangeService.instance.login(LoginRequest(username, password))
            .enqueue(object : Callback<AuthResponse> {
                override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                    if (response.isSuccessful) {
                        token = response.body()?.token
                        updateAuthUI()
                        Snackbar.make(rootLayout, "Logged in successfully", Snackbar.LENGTH_SHORT).show()
                    } else {
                        Snackbar.make(rootLayout, "Login failed: ${response.code()}", Snackbar.LENGTH_LONG).show()
                    }
                }

                override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                    Snackbar.make(rootLayout, "Login error: ${t.message}", Snackbar.LENGTH_LONG).show()
                }
            })
    }

    private fun register(username: String, password: String) {
        ExchangeService.instance.register(RegisterRequest(username, password))
            .enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {
                    if (response.isSuccessful || response.code() == 201) {
                        Snackbar.make(rootLayout, "Registered! Please log in.", Snackbar.LENGTH_SHORT).show()
                    } else {
                        Snackbar.make(rootLayout, "Register failed: ${response.code()}", Snackbar.LENGTH_LONG).show()
                    }
                }

                override fun onFailure(call: Call<Void>, t: Throwable) {
                    Snackbar.make(rootLayout, "Register error: ${t.message}", Snackbar.LENGTH_LONG).show()
                }
            })
    }

    private fun fundWallet(wallet: Wallet) {
        ExchangeService.instance.updateWallet("Bearer $token", wallet)
            .enqueue(object : Callback<Wallet> {
                override fun onResponse(call: Call<Wallet>, response: Response<Wallet>) {
                    if (response.isSuccessful) {
                        Snackbar.make(rootLayout, "Wallet funded successfully", Snackbar.LENGTH_SHORT).show()
                    } else {
                        Snackbar.make(rootLayout, "Wallet error: ${response.code()}", Snackbar.LENGTH_LONG).show()
                    }
                }

                override fun onFailure(call: Call<Wallet>, t: Throwable) {
                    Snackbar.make(rootLayout, "Wallet error: ${t.message}", Snackbar.LENGTH_LONG).show()
                }
            })
    }

    private fun showTransactionDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_transaction, null)
        AlertDialog.Builder(this)
            .setTitle("Add Transaction")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val usdInput = dialogView.findViewById<TextInputLayout>(R.id.txtInptUsdAmount)
                    .editText?.text.toString().toFloatOrNull()
                val lbpInput = dialogView.findViewById<TextInputLayout>(R.id.txtInptLbpAmount)
                    .editText?.text.toString().toFloatOrNull()
                val isBuyUsd = dialogView.findViewById<RadioGroup>(R.id.rdGrpTransactionType)
                    .checkedRadioButtonId == R.id.rdBtnBuyUsd

                if (usdInput != null && lbpInput != null) {
                    addTransaction(Transaction(usdInput, lbpInput, isBuyUsd))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addTransaction(transaction: Transaction) {
        ExchangeService.instance.addTransaction("Bearer $token", transaction)
            .enqueue(object : Callback<TransactionResponse> {
                override fun onResponse(call: Call<TransactionResponse>, response: Response<TransactionResponse>) {
                    Log.d("Transaction", "HTTP ${response.code()} body=${response.body()} err=${response.errorBody()?.string()}")
                    if (response.isSuccessful && response.body()?.ok == true) {
                        Snackbar.make(rootLayout, "Transaction added successfully", Snackbar.LENGTH_SHORT).show()
                    } else {
                        Snackbar.make(rootLayout, "Server error: ${response.code()}", Snackbar.LENGTH_LONG).show()
                    }
                }

                override fun onFailure(call: Call<TransactionResponse>, t: Throwable) {
                    Log.e("Transaction", "onFailure: ${t.message}", t)
                    Snackbar.make(rootLayout, "Failed: ${t.message}", Snackbar.LENGTH_LONG).show()
                }
            })
    }
}
