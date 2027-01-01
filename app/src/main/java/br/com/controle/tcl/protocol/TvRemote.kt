package br.com.controle.tcl.protocol

import android.content.Context
import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.math.BigInteger
import java.security.cert.X509Certificate
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.crypto.KeyGenerator

internal class TvRemote(context: Context) {
    private val identity by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { ClientIdentity.load(context.applicationContext) }
    private val store get() = identity.first
    private val clientCert get() = identity.second
    private var socket: javax.net.ssl.SSLSocket? = null
    @Volatile private var output: java.io.OutputStream? = null
    private val lock = Any()
    private fun tls(): SSLContext {
        val kmf=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()); kmf.init(store,"tcl-local-remote".toCharArray())
        val trust=object:X509TrustManager { override fun getAcceptedIssuers()= emptyArray<X509Certificate>(); override fun checkClientTrusted(c:Array<out X509Certificate>,a:String){}; override fun checkServerTrusted(c:Array<out X509Certificate>,a:String){} }
        return SSLContext.getInstance("TLS").apply { init(kmf.keyManagers, arrayOf<TrustManager>(trust), null) }
    }
    private var pending: javax.net.ssl.SSLSocket? = null
    private var pendingPeer: X509Certificate? = null
    private fun pairSend(out:java.io.OutputStream,field:Int,payload:ByteArray) = Proto.writeDelimited(out,Proto.combine(Proto.ints(1 to 2L),Proto.message(field to payload)))
    private fun pairAck(input:java.io.InputStream) { val f=Proto.readFields(Proto.readDelimited(input)); val st=Proto.number(f,2); if(st!=200L) error("TV recusou o pareamento (código $st).") }
    fun beginPair(ip:String) {
        val s=tls().socketFactory.createSocket() as javax.net.ssl.SSLSocket
        s.connect(InetSocketAddress(ip,6467),5000); s.soTimeout=15000; s.startHandshake()
        try {
            val peer=s.session.peerCertificates.first() as X509Certificate
            val out=s.outputStream; val input=s.inputStream
            pairSend(out,10,Proto.message(1 to "androidtvremote".toByteArray(),2 to "Controle TCL".toByteArray())); pairAck(input)
            val enc=Proto.message(1 to Proto.message(1 to Proto.ints(1 to 3L,2 to 6L)),2 to Proto.message(1 to Proto.ints(1 to 3L,2 to 6L)),3 to Proto.ints(1 to 1L))
            pairSend(out,20,enc); pairAck(input)
            pairSend(out,30,Proto.message(1 to Proto.ints(1 to 3L,2 to 6L),2 to Proto.ints(1 to 1L))); pairAck(input)
            pending=s; pendingPeer=peer
        } catch(e:Exception) { s.close(); throw e }
    }
    fun completePair(code:String) {
        require(code.matches(Regex("(?i)[0-9a-f]{6}"))) { "Digite os 6 caracteres exibidos na TV." }
        val s=pending ?: error("Inicie o pareamento novamente."); val peer=pendingPeer ?: error("Inicie o pareamento novamente.")
        try {
            val bytes=code.chunked(2).map{it.toInt(16).toByte()}.toByteArray()
            val cp=clientCert.publicKey as java.security.interfaces.RSAPublicKey; val tp=peer.publicKey as java.security.interfaces.RSAPublicKey
            fun unsigned(n:BigInteger)=n.toByteArray().let{if(it.size>1 && it[0]==0.toByte())it.copyOfRange(1,it.size) else it}
            val digest=MessageDigest.getInstance("SHA-256").digest(unsigned(cp.modulus)+unsigned(cp.publicExponent)+unsigned(tp.modulus)+unsigned(tp.publicExponent)+bytes.copyOfRange(1,3))
            require(digest[0]==bytes[0]) { "Código incorreto. Confira os 6 caracteres na TV." }
            pairSend(s.outputStream,40,Proto.message(1 to Proto.bytes(digest))); pairAck(s.inputStream)
        } finally { s.close(); pending=null; pendingPeer=null }
    }    fun connect(ip:String, onState:(Boolean,String)->Unit) {
        disconnect()
        Thread {
            try {
                val s=tls().socketFactory.createSocket() as javax.net.ssl.SSLSocket
                s.connect(InetSocketAddress(ip,6466),5000); s.soTimeout=0; s.startHandshake(); socket=s; output=s.outputStream
                val input=s.inputStream
                var active=false
                while(true) {
                    val outer=Proto.readFields(Proto.readDelimited(input))
                    val payload=outer.keys.firstOrNull() ?: continue
                    when(payload) {
                        1 -> { val cfg=outer[payload]!!.first(); val offered=Proto.readFields(cfg); val features=Proto.number(offered,1,3L) and 3L
                            val info=Proto.combine(Proto.message(1 to "TCL Android TV".toByteArray(),2 to "TCL".toByteArray()),Proto.ints(3 to 1L),Proto.message(4 to android.os.Build.VERSION.SDK_INT.toString().toByteArray(),5 to "Controle TCL".toByteArray(),6 to "1.0".toByteArray()))
                            send(1,Proto.message(1 to Proto.ints(1 to features),2 to info)) }
                        2 -> { send(2,Proto.message(1 to Proto.ints(1 to 3L))); active=true; onState(true,"Conectado à TV") }
                        8 -> { val ping=Proto.readFields(outer[payload]!!.first()); send(9,Proto.message(1 to Proto.ints(1 to Proto.number(ping,1)))) }
                    }
                }
            } catch(e:Exception) { output=null; socket?.close(); socket=null; onState(false,e.message ?: "Não foi possível conectar") }
        }.start()
    }
    fun key(androidKeyCode:Int) {
        synchronized(lock) { val s=socket ?: return; val out=output ?: return
            val key=Proto.message(1 to Proto.ints(1 to androidKeyCode.toLong()),2 to Proto.ints(1 to 3L))
            Proto.writeDelimited(out,Proto.message(10 to key)) }
    }
    private fun send(field:Int,payload:ByteArray) { synchronized(lock) { output?.let { Proto.writeDelimited(it,Proto.message(field to payload)) } } }
    fun disconnect() { try { socket?.close() } catch(_:Exception){}; socket=null; output=null }
}






