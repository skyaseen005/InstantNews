package com.instantnews.newapp.ui.Profile

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.instantnews.newapp.CountryActivity
import com.instantnews.newapp.LoginScreen
import com.instantnews.newapp.ProfileTopicBadgeAdapter
import com.instantnews.newapp.R
import com.instantnews.newapp.TopicActivity
import com.instantnews.newapp.databinding.ActivityProfileBinding
import com.instantnews.newapp.databinding.DialogChangePasswordBinding
import com.instantnews.newapp.databinding.DialogEditNameBinding
import java.text.SimpleDateFormat
import java.util.*

class ProfileFragment : Fragment() {

    private var _b: ActivityProfileBinding? = null
    private val b get() = _b!!

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var user: FirebaseUser

    // Stats (fetched from Firestore)
    private var articlesRead    = 0
    private var articlesSaved   = 0
    private var daysStreak      = 0
    private var selectedTopics  = listOf<String>()
    private var selectedCountry = ""
    private var joinDate        = ""

    // Topic colors map
    private val topicColors = mapOf(
        "Entertainment" to "#8B2FC9",
        "Science"       to "#1A8FE3",
        "Sports"        to "#1DB954",
        "Business"      to "#5A9E2F",
        "Technology"    to "#4361EE",
        "Health"        to "#E84393",
        "Politics"      to "#D4702A",
        "Travel"        to "#0ABDE3",
        "Education"     to "#3A86FF",
        "Environment"   to "#2ECC71",
        "World"         to "#00A8E8",
        "Food"          to "#FF9F43",
        "Lifestyle"     to "#9B59B6"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _b = ActivityProfileBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db   = FirebaseFirestore.getInstance()

        val currentUser = auth.currentUser
        if (currentUser == null) {
            goToLogin()
            return
        }
        user = currentUser

        // Set status bar color on the host activity
        activity?.window?.statusBarColor = Color.parseColor("#0D0D12")

        setupToolbar()
        loadUserInfo()
        loadFirestoreData()
        setupButtons()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }

    // ── Toolbar ───────────────────────────────────────────────
    private fun setupToolbar() {
        b.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    // ── Load Firebase Auth user data ──────────────────────────
    private fun loadUserInfo() {
        val displayName = user.displayName ?: "News Reader"
        val email       = user.email ?: ""
        val photoUrl    = user.photoUrl

        // Avatar: photo or initials
        if (photoUrl != null) {
            Glide.with(this).load(photoUrl).circleCrop().into(b.imgAvatar)
            b.tvAvatarInitials.visibility = View.GONE
        } else {
            b.tvAvatarInitials.text = getInitials(displayName)
            b.tvAvatarInitials.visibility = View.VISIBLE
        }

        b.tvUserName.text  = displayName
        b.tvUserEmail.text = email

        // Verified badge
        b.tvVerifiedBadge.visibility =
            if (user.isEmailVerified) View.VISIBLE else View.GONE

        // Join date from Firebase metadata
        val creationMs = user.metadata?.creationTimestamp ?: 0L
        joinDate = if (creationMs > 0) {
            SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(creationMs))
        } else "Recently"
        b.tvJoinDate.text = "Member since $joinDate"
    }

    // ── Load Firestore stats & preferences ───────────────────
    private fun loadFirestoreData() {
        b.progressStats.visibility = View.VISIBLE

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (!isAdded) return@addOnSuccessListener
                b.progressStats.visibility = View.GONE

                articlesRead    = (doc.getLong("articles_read")  ?: 0L).toInt()
                articlesSaved   = (doc.getLong("articles_saved") ?: 0L).toInt()
                daysStreak      = (doc.getLong("days_streak")    ?: 0L).toInt()
                selectedCountry = doc.getString("country")        ?: "Global"
                @Suppress("UNCHECKED_CAST")
                selectedTopics  = (doc.get("topics") as? List<String>) ?: emptyList()

                updateStatsUI()
                updateTopicsUI()
                updateCountryUI()
            }
            .addOnFailureListener {
                if (!isAdded) return@addOnFailureListener
                b.progressStats.visibility = View.GONE
                updateStatsUI() // show zeros
            }
    }

    // ── Stats row ─────────────────────────────────────────────
    private fun updateStatsUI() {
        b.tvStatRead.text   = articlesRead.toString()
        b.tvStatSaved.text  = articlesSaved.toString()
        b.tvStatStreak.text = "$daysStreak 🔥"

        // Animate counters
        animateCounter(b.tvStatRead,  articlesRead)
        animateCounter(b.tvStatSaved, articlesSaved)
    }

    private fun animateCounter(tv: android.widget.TextView, target: Int) {
        val animator = android.animation.ValueAnimator.ofInt(0, target)
        animator.duration = 800
        animator.interpolator = android.view.animation.DecelerateInterpolator()
        animator.addUpdateListener { tv.text = it.animatedValue.toString() }
        animator.start()
    }

    // ── Topics ────────────────────────────────────────────────
    private fun updateTopicsUI() {
        if (selectedTopics.isEmpty()) {
            b.tvNoTopics.visibility    = View.VISIBLE
            b.rvTopicBadges.visibility = View.GONE
            return
        }
        b.tvNoTopics.visibility    = View.GONE
        b.rvTopicBadges.visibility = View.VISIBLE

        val adapter = ProfileTopicBadgeAdapter(selectedTopics, topicColors) { topic ->
            Toast.makeText(requireContext(), "Showing news for: $topic", Toast.LENGTH_SHORT).show()
        }
        b.rvTopicBadges.layoutManager = GridLayoutManager(requireContext(), 3)
        b.rvTopicBadges.adapter = adapter
    }

    // ── Country ───────────────────────────────────────────────
    private fun updateCountryUI() {
        b.tvCountryValue.text = selectedCountry.ifEmpty { "Not set" }
    }

    // ── Buttons ───────────────────────────────────────────────
    private fun setupButtons() {
        // Edit name
        b.btnEditName.setOnClickListener { showEditNameDialog() }

        // Change password
        b.btnChangePassword.setOnClickListener { showChangePasswordDialog() }

        // Resend verification
        b.btnResendVerification.visibility =
            if (!user.isEmailVerified) View.VISIBLE else View.GONE
        b.btnResendVerification.setOnClickListener { resendVerificationEmail() }

        // Change topics → go back to TopicActivity
        b.btnChangeTopics.setOnClickListener {
            val intent = Intent(requireContext(), TopicActivity::class.java).apply {
                putExtra("country_name", selectedCountry)
                putExtra("from_profile", true)
            }
            startActivity(intent)
        }

        // Change country
        b.btnChangeCountry.setOnClickListener {
            val intent = Intent(requireContext(), CountryActivity::class.java).apply {
                putExtra("from_profile", true)
            }
            startActivity(intent)
        }

        // Share app
        b.btnShare.setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "📰 I'm using Instant News — AI-powered news app!\n" +
                            "Get breaking news + AI summaries every day.\n" +
                            "Download it now!"
                )
            }
            startActivity(Intent.createChooser(shareIntent, "Share Instant News"))
        }

        // Delete account
        b.btnDeleteAccount.setOnClickListener { showDeleteAccountDialog() }

        // Logout
        b.btnLogout.setOnClickListener { showLogoutDialog() }
    }

    // ── Edit Name Dialog ──────────────────────────────────────
    private fun showEditNameDialog() {
        val dialogBinding = DialogEditNameBinding.inflate(layoutInflater)
        dialogBinding.etNewName.setText(user.displayName ?: "")

        AlertDialog.Builder(requireContext(), R.style.DarkDialogTheme)
            .setTitle("Edit Display Name")
            .setView(dialogBinding.root)
            .setPositiveButton("Save") { _, _ ->
                val newName = dialogBinding.etNewName.text.toString().trim()
                if (newName.length < 2) {
                    Toast.makeText(requireContext(), "Name too short", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                updateDisplayName(newName)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateDisplayName(newName: String) {
        val profileUpdate = UserProfileChangeRequest.Builder()
            .setDisplayName(newName)
            .build()

        b.progressStats.visibility = View.VISIBLE
        user.updateProfile(profileUpdate).addOnCompleteListener { task ->
            if (!isAdded) return@addOnCompleteListener
            b.progressStats.visibility = View.GONE
            if (task.isSuccessful) {
                b.tvUserName.text = newName
                b.tvAvatarInitials.text = getInitials(newName)
                // Also save to Firestore
                db.collection("users").document(user.uid)
                    .set(mapOf("display_name" to newName), SetOptions.merge())
                Toast.makeText(requireContext(), "✅ Name updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Failed to update name", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ── Change Password Dialog ────────────────────────────────
    private fun showChangePasswordDialog() {
        val dialogBinding = DialogChangePasswordBinding.inflate(layoutInflater)

        AlertDialog.Builder(requireContext(), R.style.DarkDialogTheme)
            .setTitle("Change Password")
            .setView(dialogBinding.root)
            .setPositiveButton("Update") { _, _ ->
                val currentPwd = dialogBinding.etCurrentPassword.text.toString()
                val newPwd     = dialogBinding.etNewPassword.text.toString()
                val confirmPwd = dialogBinding.etConfirmNewPassword.text.toString()

                when {
                    currentPwd.isEmpty() -> Toast.makeText(requireContext(), "Enter current password", Toast.LENGTH_SHORT).show()
                    newPwd.length < 6    -> Toast.makeText(requireContext(), "New password must be 6+ chars", Toast.LENGTH_SHORT).show()
                    newPwd != confirmPwd -> Toast.makeText(requireContext(), "Passwords don't match", Toast.LENGTH_SHORT).show()
                    else                 -> reauthAndChangePassword(currentPwd, newPwd)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun reauthAndChangePassword(currentPwd: String, newPwd: String) {
        val email = user.email ?: return
        val credential = EmailAuthProvider.getCredential(email, currentPwd)

        b.progressStats.visibility = View.VISIBLE
        user.reauthenticate(credential).addOnCompleteListener { reauth ->
            if (!isAdded) return@addOnCompleteListener
            if (!reauth.isSuccessful) {
                b.progressStats.visibility = View.GONE
                Toast.makeText(requireContext(), "Current password is incorrect", Toast.LENGTH_SHORT).show()
                return@addOnCompleteListener
            }
            user.updatePassword(newPwd).addOnCompleteListener { update ->
                if (!isAdded) return@addOnCompleteListener
                b.progressStats.visibility = View.GONE
                if (update.isSuccessful) {
                    Toast.makeText(requireContext(), "✅ Password changed successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Failed: ${update.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // ── Resend Verification ───────────────────────────────────
    private fun resendVerificationEmail() {
        user.sendEmailVerification().addOnCompleteListener { task ->
            if (!isAdded) return@addOnCompleteListener
            if (task.isSuccessful) {
                Toast.makeText(requireContext(), "✅ Verification email sent to ${user.email}", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(requireContext(), "Failed to send email", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ── Delete Account Dialog ─────────────────────────────────
    private fun showDeleteAccountDialog() {
        AlertDialog.Builder(requireContext(), R.style.DarkDialogTheme)
            .setTitle("⚠️ Delete Account")
            .setMessage("This will permanently delete your account and all your data. This cannot be undone.")
            .setPositiveButton("Delete Forever") { _, _ -> deleteAccount() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAccount() {
        b.progressStats.visibility = View.VISIBLE
        // Delete Firestore data first
        db.collection("users").document(user.uid).delete()
            .addOnCompleteListener {
                if (!isAdded) return@addOnCompleteListener
                // Then delete Firebase Auth account
                user.delete().addOnCompleteListener { task ->
                    if (!isAdded) return@addOnCompleteListener
                    b.progressStats.visibility = View.GONE
                    if (task.isSuccessful) {
                        Toast.makeText(requireContext(), "Account deleted. Goodbye! 👋", Toast.LENGTH_LONG).show()
                        goToLogin()
                    } else {
                        Toast.makeText(requireContext(), "Failed — please re-login and try again", Toast.LENGTH_LONG).show()
                    }
                }
            }
    }

    // ── Logout Dialog ─────────────────────────────────────────
    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext(), R.style.DarkDialogTheme)
            .setTitle("Log Out")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Log Out") { _, _ ->
                auth.signOut()
                // Clear remember me prefs
                requireActivity().getSharedPreferences(LoginScreen.PREFS_NAME, android.content.Context.MODE_PRIVATE)
                    .edit().clear().apply()
                goToLogin()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ── Helpers ───────────────────────────────────────────────
    private fun getInitials(name: String): String {
        val parts = name.trim().split(" ")
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 && parts[0].isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "?"
        }
    }

    private fun goToLogin() {
        val intent = Intent(requireContext(), LoginScreen::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        activity?.finish()
    }

    // ── Companion (call from elsewhere in the app) ────────────
    companion object {
        fun newInstance() = ProfileFragment()

        fun incrementArticlesRead(db: FirebaseFirestore, uid: String) {
            db.collection("users").document(uid)
                .update("articles_read", com.google.firebase.firestore.FieldValue.increment(1))
        }

        fun incrementArticlesSaved(db: FirebaseFirestore, uid: String) {
            db.collection("users").document(uid)
                .update("articles_saved", com.google.firebase.firestore.FieldValue.increment(1))
        }

        fun saveUserTopicsAndCountry(
            db: FirebaseFirestore,
            uid: String,
            country: String,
            topics: List<String>
        ) {
            db.collection("users").document(uid)
                .set(
                    mapOf("country" to country, "topics" to topics),
                    SetOptions.merge()
                )
        }
    }
}