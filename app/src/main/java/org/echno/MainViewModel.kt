package org.echno

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.echno.core.auth.SessionManager
import org.echno.core.auth.SessionState
import org.echno.core.network.ApiResult
import org.echno.feature.organization.data.OrganizationRepository
import org.echno.feature.organization.domain.Organization

/** Activity-level state: the session, which decides the app's first screen, and the account actions. */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val organizationRepository: OrganizationRepository,
    private val clock: Clock
) : ViewModel() {
    val sessionState: StateFlow<SessionState> = sessionManager.state

    /** The user's organizations as the server lists them, or null until it has answered. */
    private val organizations = MutableStateFlow<List<Organization>?>(null)

    /** When [organizations] was last read, in epoch millis. */
    private var checkedAt = 0L

    /**
     * Offer "Switch organization" only when there is another one to switch to. The server decides; until it
     * has answered, the memberships in the access token do.
     */
    val canSwitchOrganization: StateFlow<Boolean> =
        combine(sessionManager.state, organizations) { _, known -> (known?.size ?: sessionManager.memberOrganizationIds().size) > 1 }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            sessionManager.state.collectLatest { state ->
                if (state is SessionState.SignedOut) organizations.value = null
                checkMembership()
            }
        }
    }

    /** The app came to the front: memberships may have changed while it was away. */
    fun onAppStarted() {
        if (clock.millis() - checkedAt >= CHECK_AGAIN_AFTER_MS) viewModelScope.launch { checkMembership() }
    }

    /**
     * Reads the user's organizations. When the selected one isn't among them any more, goes back to the
     * picker, instead of leaving them in an app where every request is refused. Offline, nothing changes.
     */
    private suspend fun checkMembership() {
        val selected = selectedOrganizationId() ?: return
        val result = organizationRepository.getMyOrganizations(sessionManager.memberOrganizationIds())
        // Signed out, or another organization chosen, while waiting: this answer is about the past.
        if (result !is ApiResult.Success || selectedOrganizationId() != selected) return
        checkedAt = clock.millis()
        organizations.value = result.data
        if (result.data.none { it.id == selected }) sessionManager.selectOrganization(null)
    }

    private fun selectedOrganizationId(): Long? = (sessionManager.state.value as? SessionState.SignedIn)?.organizationId

    fun switchOrganization() {
        viewModelScope.launch { sessionManager.selectOrganization(null) }
    }

    fun signOut() {
        viewModelScope.launch { sessionManager.signOut() }
    }

    companion object {
        /** Coming back to the app sooner than this doesn't check the memberships again. */
        const val CHECK_AGAIN_AFTER_MS = 60_000L
    }
}
