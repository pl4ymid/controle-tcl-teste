package br.com.controle.tcl.protocol

import android.content.Context
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.io.File
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Security
import java.security.cert.X509Certificate
import java.util.Date

internal object ClientIdentity {
    private const val fileName = "tv-client.p12"
    private const val password = "tcl-local-remote"
    fun load(context: Context): Pair<KeyStore, X509Certificate> {
        if (Security.getProvider("BC") == null) Security.addProvider(BouncyCastleProvider())
        val file = File(context.filesDir, fileName)
        val store = KeyStore.getInstance("PKCS12")
        if (file.exists()) file.inputStream().use { store.load(it, password.toCharArray()) }
        else {
            store.load(null, password.toCharArray())
            val generator = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
            val keys = generator.generateKeyPair()
            val cert = certificate(keys)
            store.setKeyEntry("remote", keys.private, password.toCharArray(), arrayOf(cert))
            file.outputStream().use { store.store(it, password.toCharArray()) }
        }
        val cert = store.getCertificate("remote") as X509Certificate
        return store to cert
    }
    private fun certificate(keys: KeyPair): X509Certificate {
        val dn = "CN=TCL Remote ${BigInteger(48, java.security.SecureRandom()).toString(16)}"
        val name = X500Name(dn)
        val now = System.currentTimeMillis()
        val builder = JcaX509v3CertificateBuilder(name, BigInteger(96, java.security.SecureRandom()), Date(now-60_000), Date(now+10L*365*24*60*60*1000), name, keys.public)
        val signer = JcaContentSignerBuilder("SHA256withRSA").setProvider("BC").build(keys.private)
        return org.bouncycastle.cert.jcajce.JcaX509CertificateConverter().setProvider("BC").getCertificate(builder.build(signer))
    }
}
