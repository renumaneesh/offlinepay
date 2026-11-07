package com.offlinepay.service

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.offlinepay.util.UssdStageManager

/**
 * Accessibility service for auto-filling UPI IDs into the system USSD dialog (*99#)
 * and capturing transaction confirmation reference IDs.
 *
 * Scoped strictly to system telephony/dialer packages (e.g. `com.android.phone`).
 * Operates 100% offline without network permissions.
 */
class UssdAutoFillService : AccessibilityService() {

    companion object {
        private const val TAG = "UssdAutoFillService"

        // Recognized USSD prompt keywords for entering a UPI ID
        private val UPI_PROMPT_KEYWORDS = listOf(
            "upi id",
            "beneficiary",
            "vpa",
            "enter upi",
            "virtual address"
        )

        // Regex for capturing NPCI / bank USSD reference numbers from response screens
        // Matches e.g. "RefId: 185848014510", "Ref Id: 426611...", "UPI Ref: NPCI..."
        private val REF_ID_REGEX = Regex(
            """(?i)(?:RefId|Ref\s*Id|Ref\s*No|UPI\s*Ref)[:\s]+([0-9A-Za-z]+)"""
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val rootNode = rootInActiveWindow ?: return

        try {
            // 1. Collect visible text from the current dialog
            val fullText = buildString {
                collectText(rootNode, this)
            }

            // 2. Check for Transaction Reference ID (RefId) in the dialog
            inspectForRefId(fullText)

            // 3. Check for UPI ID entry dialog and auto-fill if staged
            inspectAndAutoFillUpiId(rootNode, fullText)
        } catch (e: Exception) {
            Log.e(TAG, "Error processing accessibility event", e)
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "UssdAutoFillService interrupted")
    }

    /**
     * Inspects dialog text for RefId and captures it into [UssdStageManager].
     */
    private fun inspectForRefId(text: String) {
        val match = REF_ID_REGEX.find(text)
        if (match != null) {
            val refId = match.groupValues[1]
            Log.i(TAG, "Captured USSD RefId: $refId")
            UssdStageManager.captureRefId(refId)
        }
    }

    /**
     * Checks if the active window is prompting for a UPI ID, and if so,
     * fills in the staged VPA and taps Send.
     */
    private fun inspectAndAutoFillUpiId(rootNode: AccessibilityNodeInfo, fullText: String) {
        val stagedVpa = UssdStageManager.getStagedVpa() ?: return
        if (UssdStageManager.wasVpaInjected()) return

        val lowerText = fullText.lowercase()
        val isUpiPrompt = UPI_PROMPT_KEYWORDS.any { lowerText.contains(it) }

        if (isUpiPrompt) {
            val editTextNode = findEditText(rootNode)
            if (editTextNode != null) {
                val args = Bundle().apply {
                    putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        stagedVpa
                    )
                }
                val setOk = editTextNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                if (setOk) {
                    UssdStageManager.markVpaInjected()
                    Log.i(TAG, "Successfully injected staged VPA: $stagedVpa")

                    // Find and click 'Send' or 'Submit' button
                    val sendBtn = findSendButton(rootNode)
                    sendBtn?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }
        }
    }

    /**
     * Recursively traverses accessibility nodes to collect all user-facing text.
     */
    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder) {
        if (node == null) return
        val text = node.text
        if (!text.isNullOrBlank()) {
            sb.append(text).append(" ")
        }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), sb)
        }
    }

    /**
     * Finds the first editable text field in the USSD dialog.
     */
    private fun findEditText(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.className == "android.widget.EditText" || node.isEditable) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findEditText(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    /**
     * Finds the 'Send' / 'Submit' confirmation button in the USSD dialog.
     */
    private fun findSendButton(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        val text = node.text?.toString()?.trim()
        if (text.equals("Send", ignoreCase = true) || text.equals("Submit", ignoreCase = true)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val found = findSendButton(node.getChild(i))
            if (found != null) return found
        }
        return null
    }
}

