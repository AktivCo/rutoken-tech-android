/*
 * Copyright (c) 2024, Aktiv-Soft JSC.
 * See the LICENSE file at the top-level directory of this distribution.
 * All Rights Reserved.
 */

package ru.rutoken.tech.koin

import androidx.room.Room
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.androidx.viewmodel.dsl.viewModelOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.rutoken.pkcs11wrapper.main.Pkcs11Module
import ru.rutoken.tech.database.Database
import ru.rutoken.tech.helpers.AssetsHelper
import ru.rutoken.tech.helpers.FilesHelper
import ru.rutoken.tech.pcsc.ControlPanelPrompt
import ru.rutoken.tech.pkcs11.Pkcs11Launcher
import ru.rutoken.tech.pkcs11.RtPkcs11Module
import ru.rutoken.tech.repository.bank.BankUserRepository
import ru.rutoken.tech.repository.bank.BankUserRepositoryImpl
import ru.rutoken.tech.repository.shift.signeddocument.ShiftSignedDocumentRepository
import ru.rutoken.tech.repository.shift.signeddocument.ShiftSignedDocumentRepositoryImpl
import ru.rutoken.tech.repository.shift.user.ShiftUserRepository
import ru.rutoken.tech.repository.shift.user.ShiftUserRepositoryImpl
import ru.rutoken.tech.session.AppSessionHolder
import ru.rutoken.tech.tokenmanager.TokenManager
import ru.rutoken.tech.ui.bank.choosecertificate.ChooseNewCertificateViewModel
import ru.rutoken.tech.ui.bank.payment.PaymentViewModel
import ru.rutoken.tech.ui.bank.payments.PaymentsViewModel
import ru.rutoken.tech.ui.bank.startscreen.BankStartScreenViewModel
import ru.rutoken.tech.ui.ca.generateobjects.certificate.GenerateCertificateViewModel
import ru.rutoken.tech.ui.ca.generateobjects.keypair.GenerateKeyPairViewModel
import ru.rutoken.tech.ui.ca.tokeninfo.CaTokenInfoViewModel
import ru.rutoken.tech.ui.shift.choosecertificate.ChooseNewShiftCertificateViewModel
import ru.rutoken.tech.ui.shift.documents.DocumentsViewModel
import ru.rutoken.tech.ui.shift.documentspreview.DocumentsPreviewViewModel
import ru.rutoken.tech.ui.shift.sign.DocumentsSignViewModel
import ru.rutoken.tech.ui.shift.startscreen.ShiftStartScreenViewModel
import ru.rutoken.tech.ui.tokenauth.EnterPinViewModel
import ru.rutoken.tech.ui.tokenauth.LoginViewModel

val koinModule = module {
    single { RtPkcs11Module() } bind Pkcs11Module::class
    single { Pkcs11Launcher(get()) }
    single {
        Room.databaseBuilder(androidContext(), Database::class.java, "rutoken_tech_database")
            .build()
    }
    single<BankUserRepository> { BankUserRepositoryImpl(get()) }
    single<ShiftUserRepository> { ShiftUserRepositoryImpl(get()) }
    single<ShiftSignedDocumentRepository> { ShiftSignedDocumentRepositoryImpl(get()) }
    single { TokenManager() }
    single { AppSessionHolder() }
    single { ControlPanelPrompt(androidContext()) }
    singleOf(::AssetsHelper)
    singleOf(::FilesHelper)

    viewModel { LoginViewModel(androidContext(), get(), get(), get(), get(), get()) }
    viewModel { CaTokenInfoViewModel(androidContext(), get()) }
    viewModel { GenerateKeyPairViewModel(get(), get()) }
    viewModel { EnterPinViewModel(get(), get(), get()) }
    viewModel { GenerateCertificateViewModel(get(), get()) }
    viewModel { BankStartScreenViewModel(get(), get(), get()) }
    viewModel { ShiftStartScreenViewModel(get(), get(), get()) }
    viewModel { ChooseNewCertificateViewModel(get(), get(), get()) }
    viewModel { ChooseNewShiftCertificateViewModel(get(), get()) }
    viewModelOf(::DocumentsViewModel)
    viewModelOf(::DocumentsPreviewViewModel)
    viewModelOf(::DocumentsSignViewModel)
    viewModel { PaymentsViewModel(get()) }
    viewModelOf(::PaymentViewModel)
}
