/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.ui.tokenauth

import android.content.Context
import androidx.annotation.MainThread
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.bouncycastle.asn1.x500.style.BCStyle
import org.bouncycastle.cert.X509CertificateHolder
import ru.rutoken.pkcs11wrapper.constant.standard.Pkcs11UserType
import ru.rutoken.pkcs11wrapper.datatype.Pkcs11TokenInfo
import ru.rutoken.pkcs11wrapper.rutoken.main.RtPkcs11Session
import ru.rutoken.tech.R
import ru.rutoken.tech.pkcs11.Pkcs11CallScope.withPkcs11CallContext
import ru.rutoken.tech.pkcs11.findobjects.Gost256CertificateAndKeyContainer
import ru.rutoken.tech.pkcs11.findobjects.findEcKeyPairsWithoutCertificate
import ru.rutoken.tech.pkcs11.findobjects.findGost256CertificateAndKeyContainerByCkaId
import ru.rutoken.tech.pkcs11.findobjects.findGost256CertificateAndKeyContainers
import ru.rutoken.tech.pkcs11.findobjects.findGost256KeyContainers
import ru.rutoken.tech.pkcs11.serialNumberTrimmed
import ru.rutoken.tech.repository.bank.BankUserRepository
import ru.rutoken.tech.repository.shift.signeddocument.ShiftSignedDocumentRepository
import ru.rutoken.tech.repository.shift.user.ShiftUserRepository
import ru.rutoken.tech.session.AppSession
import ru.rutoken.tech.session.AppSessionHolder
import ru.rutoken.tech.session.AppSessionType
import ru.rutoken.tech.session.AppSessionType.BANK_USER_ADDING_SESSION
import ru.rutoken.tech.session.AppSessionType.BANK_USER_LOGIN_SESSION
import ru.rutoken.tech.session.AppSessionType.CA_SESSION
import ru.rutoken.tech.session.AppSessionType.SHIFT_USER_ADDING_SESSION
import ru.rutoken.tech.session.AppSessionType.SHIFT_USER_LOGIN_SESSION
import ru.rutoken.tech.session.BankEncryptionAlgorithm
import ru.rutoken.tech.session.BankUserAddingAppSession
import ru.rutoken.tech.session.BankUserLoginAppSession
import ru.rutoken.tech.session.CaAppSession
import ru.rutoken.tech.session.ShiftUserAddingAppSession
import ru.rutoken.tech.session.ShiftUserLoginAppSession
import ru.rutoken.tech.session.requireBankUserLoginSession
import ru.rutoken.tech.session.requireShiftUserLoginSession
import ru.rutoken.tech.tokenmanager.RtPkcs11TokenData
import ru.rutoken.tech.tokenmanager.TokenManager
import ru.rutoken.tech.ui.Certificate
import ru.rutoken.tech.ui.bank.payments.getInitialPaymentsStorage
import ru.rutoken.tech.ui.ca.generateobjects.keypair.CkaID
import ru.rutoken.tech.ui.shift.documents.initialDocumentsStorage
import ru.rutoken.tech.ui.utils.DialogState
import ru.rutoken.tech.ui.utils.callPkcs11Operation
import ru.rutoken.tech.ui.utils.getCertificateErrorText
import ru.rutoken.tech.ui.utils.toErrorDialogData
import ru.rutoken.tech.ui.vmdelegate.ConnectTokenDelegate
import ru.rutoken.tech.utils.BusinessRuleCase.IncorrectPin
import ru.rutoken.tech.utils.BusinessRuleCase.NoSuchCertificate
import ru.rutoken.tech.utils.BusinessRuleCase.PinLocked
import ru.rutoken.tech.utils.BusinessRuleException
import ru.rutoken.tech.utils.checkSubjectRdns
import ru.rutoken.tech.utils.getFullName
import ru.rutoken.tech.utils.getIssuerRdnValue
import ru.rutoken.tech.utils.logd
import ru.rutoken.tech.utils.loge
import ru.rutoken.tech.utils.toDateString
import java.util.Date
import ru.rutoken.tech.pkcs11.findobjects.CertificateAndKeyContainer
import ru.rutoken.tech.pkcs11.findobjects.EcCertificateAndKeyContainer
import ru.rutoken.tech.pkcs11.findobjects.findCertificateAndKeyContainerByCkaId
import ru.rutoken.tech.pkcs11.findobjects.findCertificateAndKeyContainers

class LoginViewModel(
    private val applicationContext: Context,
    private val tokenManager: TokenManager,
    private val sessionHolder: AppSessionHolder,
    private val bankRepository: BankUserRepository,
    private val shiftUserRepository: ShiftUserRepository,
    private val shiftSignedDocumentRepository: ShiftSignedDocumentRepository,
) : ViewModel() {
    val connectTokenDelegate = ConnectTokenDelegate(viewModelScope)

    private val _showProgress: MutableLiveData<Boolean> = MutableLiveData(false)
    val showProgress: LiveData<Boolean> get() = _showProgress

    private val _errorDialogState = MutableLiveData(DialogState())
    val errorDialogState: LiveData<DialogState> get() = _errorDialogState

    private val _authDoneEvent = MutableLiveData(false)
    val authDoneEvent: LiveData<Boolean> get() = _authDoneEvent

    @MainThread
    fun onErrorDialogDismiss() {
        _errorDialogState.value = DialogState()
    }

    fun login(appSessionType: AppSessionType, tokenUserPin: String, invalidPinBlock: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val tokenData = when (appSessionType) {
                    BANK_USER_LOGIN_SESSION -> {
                        connectTokenDelegate.findTokenBySerialNumber(
                            tokenManager,
                            sessionHolder.requireBankUserLoginSession().tokenSerial
                        )
                    }

                    SHIFT_USER_LOGIN_SESSION -> {
                        connectTokenDelegate.findTokenBySerialNumber(
                            tokenManager,
                            sessionHolder.requireShiftUserLoginSession().tokenSerial
                        )
                    }

                    else -> {
                        with(tokenManager.getFirstTokenAsync()) {
                            if (isCompleted) getCompleted() else connectTokenDelegate.findFirstToken(tokenManager)
                        }
                    }
                }

                _showProgress.postValue(true)

                doLogin(appSessionType, tokenUserPin, tokenData)
                    .onFailure { handleLoginFailure(it, invalidPinBlock) }
                    .onSuccess { _authDoneEvent.postValue(true) }
            } catch (ignored: CancellationException) {
//                Nothing to do in case of manual cancellation
            } catch (exception: Exception) {
                handleLoginFailure(exception, invalidPinBlock)
            } finally {
                _showProgress.postValue(false)
            }
        }
    }

    private suspend fun doLogin(
        appSessionType: AppSessionType,
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
    ): Result<AppSession> {
        return runCatching {
            createAppSession(appSessionType, tokenUserPin, tokenData).also { newSession ->
                sessionHolder.setSession(newSession)
            }
        }
    }

    private suspend fun createAppSession(
        appSessionType: AppSessionType,
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
    ): AppSession {
        val tokenInfo = withPkcs11CallContext { tokenData.token.tokenInfo }

        return when (appSessionType) {
            CA_SESSION -> createCaAppSession(tokenUserPin, tokenData, tokenInfo)
            BANK_USER_ADDING_SESSION -> createBankUserAddingAppSession(tokenUserPin, tokenData, tokenInfo)
            BANK_USER_LOGIN_SESSION -> updateBankUserLoginSession(tokenUserPin, tokenData, tokenInfo)
            SHIFT_USER_ADDING_SESSION -> createShiftUserAddingAppSession(tokenUserPin, tokenData, tokenInfo)
            SHIFT_USER_LOGIN_SESSION -> updateShiftUserLoginSession(tokenUserPin, tokenData, tokenInfo)
        }
    }

    private suspend fun withTokenSession(
        tokenData: RtPkcs11TokenData,
        tokenInfo: Pkcs11TokenInfo,
        tokenUserPin: String,
        block: suspend (RtPkcs11Session) -> Unit,
    ) {
        callPkcs11Operation(_showProgress, tokenManager, tokenInfo.serialNumberTrimmed) {
            tokenData.token.openSession(true).use { session ->
                session.login(Pkcs11UserType.CKU_USER, tokenUserPin).use {
                    block(session)
                }
            }
        }
    }

    private suspend fun createCaAppSession(
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
        tokenInfo: Pkcs11TokenInfo,
    ): CaAppSession {
        var keyPairs: MutableList<CkaID> = mutableListOf()

        withTokenSession(tokenData, tokenInfo, tokenUserPin) { session ->
            keyPairs = (session.findGost256KeyContainers().map { CkaID(it.ckaId) } +
                    session.findEcKeyPairsWithoutCertificate().map { CkaID(it) }).toMutableList()
        }

        logd<LoginViewModel> { "New CA session created, found ${keyPairs.size} key pairs" }
        return CaAppSession(
            tokenUserPin = tokenUserPin,
            tokenSerial = tokenInfo.serialNumberTrimmed,
            tokenModel = tokenData.model,
            tokenLabel = tokenInfo.label,
            keyPairs = keyPairs
        )
    }

    private suspend fun createBankUserAddingAppSession(
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
        tokenInfo: Pkcs11TokenInfo,
    ): BankUserAddingAppSession {
        var certificates: List<Certificate> = listOf()

        withTokenSession(tokenData, tokenInfo, tokenUserPin) { session ->
            certificates = session.findCertificateAndKeyContainers().map { container ->
                container.toDomainCertificate()
            }.toMutableList().apply { sortBy { it.errorText != null } }
        }

        logd<LoginViewModel> { "New Bank User Adding session created" }
        return BankUserAddingAppSession(
            tokenUserPin = tokenUserPin,
            tokenSerial = tokenInfo.serialNumberTrimmed,
            certificates = certificates,
            encryptionAlgorithm = BankEncryptionAlgorithm.fromSupportedMechanisms(tokenData.token)
        )
    }

    private suspend fun createShiftUserAddingAppSession(
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
        tokenInfo: Pkcs11TokenInfo,
    ): ShiftUserAddingAppSession {
        var certificates: List<Certificate> = listOf()

        withTokenSession(tokenData, tokenInfo, tokenUserPin) { session ->
            certificates = session.findGost256CertificateAndKeyContainers().map { container ->
                container.toDomainCertificate(isShiftCertificate = true)
            }.toMutableList().apply { sortBy { it.errorText != null } }
        }

        logd<LoginViewModel> { "New Shift User Adding session created" }
        return ShiftUserAddingAppSession(
            tokenUserPin = tokenUserPin,
            tokenSerial = tokenInfo.serialNumberTrimmed,
            certificates = certificates
        )
    }

    private suspend fun updateShiftUserLoginSession(
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
        tokenInfo: Pkcs11TokenInfo,
    ): ShiftUserLoginAppSession {
        val currentShiftSession = sessionHolder.requireShiftUserLoginSession()

        withTokenSession(tokenData, tokenInfo, tokenUserPin) { session ->
            try {
                val container =
                    session.findGost256CertificateAndKeyContainerByCkaId(currentShiftSession.certificateCkaId)

                if (!currentShiftSession.certificate.contentEquals(container.certificate.encoded))
                    throw IllegalStateException("Certificate on Rutoken does not equal to the saved value")

                if (currentShiftSession.documents.isEmpty()) {
                    val signedDocuments =
                        shiftSignedDocumentRepository.getAllSignedDocumentsBySessionId(currentShiftSession.userId)
                    val signedDocumentsWithoutGroup = signedDocuments.flatMap { it.documents }

                    currentShiftSession.signedDocuments = signedDocuments
                    currentShiftSession.documents = initialDocumentsStorage.filter { document ->
                        !signedDocumentsWithoutGroup.any { it.title == document.title }
                    }
                }
            } catch (_: IllegalStateException) {
                throw BusinessRuleException(NoSuchCertificate(isBankUser = false))
            }
        }

        return currentShiftSession
    }

    private suspend fun updateBankUserLoginSession(
        tokenUserPin: String,
        tokenData: RtPkcs11TokenData,
        tokenInfo: Pkcs11TokenInfo,
    ): BankUserLoginAppSession {
        val currentBankSession = sessionHolder.requireBankUserLoginSession()

        withTokenSession(tokenData, tokenInfo, tokenUserPin) { session ->
            try {
                val container =
                    session.findCertificateAndKeyContainerByCkaId(currentBankSession.certificateCkaId)

                if (!currentBankSession.certificate.contentEquals(container.certificate.encoded))
                    throw IllegalStateException("Certificate on Rutoken does not equal to the saved value")

                if (currentBankSession.payments.isEmpty()) {
                    currentBankSession.payments = getInitialPaymentsStorage(
                        applicationContext,
                        currentBankSession.encryptionAlgorithm,
                        X509CertificateHolder(currentBankSession.certificate)
                    )
                }

                currentBankSession.operationWithToken?.let { it(session) }
            } catch (_: IllegalStateException) {
                throw BusinessRuleException(NoSuchCertificate(isBankUser = true))
            }
        }

        return currentBankSession
    }

    private suspend fun CertificateAndKeyContainer.toDomainCertificate(
        isShiftCertificate: Boolean = false,
    ): Certificate {
        val certificateEncoded = certificate.encoded
        val certificate = X509CertificateHolder(certificateEncoded).also { it.checkSubjectRdns() }

        return Certificate(
            ckaId = ckaId,
            bytes = certificateEncoded,
            name = certificate.getFullName(),
            position = certificate.getIssuerRdnValue(BCStyle.T),
            certificateExpirationDate = certificate.notAfter.toDateString(),
            organization = certificate.getIssuerRdnValue(BCStyle.O),
            algorithm = when (this) {
                is Gost256CertificateAndKeyContainer -> R.string.gost256_algorithm
                is EcCertificateAndKeyContainer -> R.string.ecdsa_secp256r1_algorithm
            },
            errorText = getErrorText(
                certificateEncoded, certificate.notBefore, certificate.notAfter, isShiftCertificate
            )
        )
    }

    private suspend fun getErrorText(
        certificateDerValue: ByteArray,
        certificateNotBefore: Date,
        certificateNotAfter: Date,
        isShiftCertificate: Boolean,
    ): String? {
        if ((!isShiftCertificate && bankRepository.findUser(certificateDerValue) != null) ||
            (isShiftCertificate && shiftUserRepository.findUser(certificateDerValue) != null)
        ) {
            return applicationContext.getString(R.string.certificate_already_used)
        }

        return applicationContext.getCertificateErrorText(certificateNotBefore, certificateNotAfter)
    }

    private fun handleLoginFailure(exception: Throwable, invalidPinBlock: (String) -> Unit) {
        loge<LoginViewModel>(exception) { "Login has ended with exception: ${exception.message}" }
        val defaultErrorHandle = {
            _errorDialogState.postValue(DialogState(showDialog = true, data = exception.toErrorDialogData()))
        }

        if (exception is BusinessRuleException) {
            when (exception.case) {
                is IncorrectPin ->
                    invalidPinBlock(
                        applicationContext.getString(R.string.invalid_pin_supporting, exception.case.retryLeft)
                    )

                is PinLocked -> {
                    invalidPinBlock(
                        applicationContext.getString(R.string.invalid_pin_supporting, 0)
                    )
                    defaultErrorHandle()
                }

                else -> defaultErrorHandle()
            }
        } else {
            defaultErrorHandle()
        }
    }
}