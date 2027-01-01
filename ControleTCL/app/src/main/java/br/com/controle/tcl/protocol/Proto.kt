package br.com.controle.tcl.protocol

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Small protobuf wire codec for Android TV Remote v2 messages. */
internal object Proto {
    fun message(vararg fields: Pair<Int, ByteArray>): ByteArray = ByteArrayOutputStream().apply {
        fields.forEach { (number, value) -> tag(number, 2); varint(value.size.toLong()); write(value) }
    }.toByteArray()
    fun ints(vararg fields: Pair<Int, Long>): ByteArray = ByteArrayOutputStream().apply {
        fields.forEach { (number, value) -> tag(number, 0); varint(value) }
    }.toByteArray()
    fun bytes(value: ByteArray): ByteArray = ByteArrayOutputStream().apply { write(value) }.toByteArray()
    fun combine(vararg parts: ByteArray): ByteArray = ByteArrayOutputStream().apply { parts.forEach { write(it) } }.toByteArray()
    private fun ByteArrayOutputStream.tag(n: Int, wire: Int) = varint(((n shl 3) or wire).toLong())
    private fun ByteArrayOutputStream.varint(input: Long) {
        var v = input
        while (v and -128L != 0L) { write(((v.toInt() and 127) or 128)); v = v ushr 7 }
        write(v.toInt())
    }
    private fun varint(input: InputStream): Long {
        var result = 0L; var shift = 0
        while (shift < 64) { val b = input.read(); if (b < 0) throw IllegalStateException("TV desconectada")
            result = result or ((b and 127).toLong() shl shift); if (b and 128 == 0) return result; shift += 7 }
        throw IllegalStateException("Mensagem inválida da TV")
    }
    fun readDelimited(input: InputStream): ByteArray {
        val size = varint(input).toInt()
        require(size in 1..65536) { "Resposta inválida da TV" }
        return ByteArray(size).also { var offset = 0; while (offset < size) { val n = input.read(it, offset, size-offset); if (n < 0) error("TV desconectada"); offset += n } }
    }
    fun writeDelimited(output: OutputStream, bytes: ByteArray) {
        var n = bytes.size
        while (n and -128 != 0) { output.write((n and 127) or 128); n = n ushr 7 }
        output.write(n); output.write(bytes); output.flush()
    }
    fun readFields(data: ByteArray): Map<Int, List<ByteArray>> {
        val result = mutableMapOf<Int, MutableList<ByteArray>>()
        var p = 0
        fun readVar(): Long { var v=0L; var s=0; while (true) { require(p<data.size); val b=data[p++].toInt() and 255; v=v or ((b and 127).toLong() shl s); if(b and 128==0)return v; s+=7 } }
        while (p < data.size) { val tag=readVar().toInt(); val field=tag ushr 3; when(tag and 7) {
            0 -> { val v=readVar(); result.getOrPut(field){ mutableListOf()}.add(longBytes(v)) }
            2 -> { val len=readVar().toInt(); require(len>=0 && p+len<=data.size); result.getOrPut(field){ mutableListOf()}.add(data.copyOfRange(p,p+len)); p+=len }
            1 -> { require(p+8<=data.size); p+=8 }
            5 -> { require(p+4<=data.size); p+=4 }
            else -> error("Protobuf inválido")
        } }
        return result
    }
    private fun longBytes(value: Long) = ByteArray(8) { i -> (value ushr (i*8)).toByte() }
    fun number(fields: Map<Int,List<ByteArray>>, field: Int, default: Long=0): Long = fields[field]?.firstOrNull()?.takeIf { it.size==8 }?.let { (0..7).fold(0L){a,i -> a or ((it[i].toLong() and 255) shl (i*8))} } ?: default
}


