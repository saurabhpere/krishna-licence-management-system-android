package com.krishna.licence.security

import android.util.Patterns
import java.util.regex.Pattern

object InputValidator {
    
    // Email validation
    fun isValidEmail(email: String): Boolean {
        if (email.isBlank() || email.length > 254) return false
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    // Password validation
    fun isValidPassword(password: String): ValidationResult {
        if (password.isBlank()) {
            return ValidationResult(false, "Password cannot be empty")
        }
        
        if (password.length < 8) {
            return ValidationResult(false, "Password must be at least 8 characters long")
        }
        
        if (password.length > 128) {
            return ValidationResult(false, "Password is too long")
        }
        
        val hasUpperCase = password.any { it.isUpperCase() }
        val hasLowerCase = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecialChar = password.any { "!@#$%^&*()_+-=[]{}|;:,.<>?".contains(it) }
        
        if (!hasUpperCase) {
            return ValidationResult(false, "Password must contain at least one uppercase letter")
        }
        
        if (!hasLowerCase) {
            return ValidationResult(false, "Password must contain at least one lowercase letter")
        }
        
        if (!hasDigit) {
            return ValidationResult(false, "Password must contain at least one digit")
        }
        
        if (!hasSpecialChar) {
            return ValidationResult(false, "Password must contain at least one special character")
        }
        
        return ValidationResult(true, "Password is valid")
    }
    
    // Name validation
    fun isValidName(name: String): ValidationResult {
        if (name.isBlank()) {
            return ValidationResult(false, "Name cannot be empty")
        }
        
        if (name.length < 2) {
            return ValidationResult(false, "Name must be at least 2 characters long")
        }
        
        if (name.length > 100) {
            return ValidationResult(false, "Name is too long")
        }
        
        // Allow letters, spaces, hyphens, and apostrophes
        val namePattern = Pattern.compile("^[a-zA-Z\\s\\-']+$")
        if (!namePattern.matcher(name).matches()) {
            return ValidationResult(false, "Name contains invalid characters")
        }
        
        return ValidationResult(true, "Name is valid")
    }
    
    // Phone validation
    fun isValidPhone(phone: String?): ValidationResult {
        if (phone.isNullOrBlank()) {
            return ValidationResult(true, "Phone is optional")
        }
        
        // Remove all non-digit characters
        val cleanPhone = phone.replace(Regex("[^\\d]"), "")
        
        if (cleanPhone.length < 10 || cleanPhone.length > 15) {
            return ValidationResult(false, "Phone number must be between 10 and 15 digits")
        }
        
        return ValidationResult(true, "Phone is valid")
    }
    
    // Sanitize input to prevent XSS
    fun sanitizeInput(input: String): String {
        return input
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#x27;")
            .replace("&", "&amp;")
            .trim()
    }
    
    // Validate pack ID
    fun isValidPackId(packId: Int): Boolean {
        return packId > 0 && packId <= 1000000 // Reasonable range
    }
    
    // Check for SQL injection patterns
    fun containsSqlInjection(input: String): Boolean {
        val sqlPatterns = listOf(
            "'.*or.*'.*=",
            "'.*and.*'.*=",
            "union.*select",
            "drop.*table",
            "delete.*from",
            "insert.*into",
            "update.*set",
            "'.*;.*--",
            "'.*;.*#",
            "'.*;.*/*"
        )
        
        val lowerInput = input.lowercase()
        return sqlPatterns.any { pattern ->
            Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(lowerInput).find()
        }
    }
    
    // Check for XSS patterns
    fun containsXss(input: String): Boolean {
        val xssPatterns = listOf(
            "<script.*>",
            "javascript:",
            "onload=",
            "onerror=",
            "onclick=",
            "onmouseover=",
            "vbscript:",
            "data:text/html"
        )
        
        val lowerInput = input.lowercase()
        return xssPatterns.any { pattern ->
            Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(lowerInput).find()
        }
    }
    
    data class ValidationResult(
        val isValid: Boolean,
        val message: String
    )
}
