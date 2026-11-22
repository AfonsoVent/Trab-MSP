package pt.unl.fct.msp.elderlyhealth.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CifraService {
    private static final byte[] MAGIA = "EHC1".getBytes(StandardCharsets.US_ASCII);
    private static final int TAMANHO_IV = 12;
    private static final int TAMANHO_TAG_BITS = 128;
    public static final int SOBRECARGA = 4 + TAMANHO_IV + TAMANHO_TAG_BITS / 8;

    private final SecretKey chave;
    private final SecureRandom random = new SecureRandom();

    public CifraService(@Value("${elderlyhealth.cripto.chave:}") String chaveBase64,
                        @Value("${elderlyhealth.storage.dir:storage}") String diretorio) {
        this.chave = new SecretKeySpec(obterChave(chaveBase64, Paths.get(diretorio)), "AES");
    }

    private byte[] obterChave(String chaveBase64, Path diretorio) {
        if (chaveBase64 != null && !chaveBase64.isBlank()) {
            return validar(Base64.getDecoder().decode(chaveBase64.trim()));
        }
        Path ficheiro = diretorio.toAbsolutePath().normalize().resolve("chave-aes256.key");
        try {
            if (Files.exists(ficheiro)) {
                return validar(Base64.getDecoder().decode(Files.readString(ficheiro).trim()));
            }
            byte[] nova = new byte[32];
            random.nextBytes(nova);
            Files.createDirectories(ficheiro.getParent());
            Files.writeString(ficheiro, Base64.getEncoder().encodeToString(nova));
            return nova;
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível obter a chave de cifra", e);
        }
    }

    private static byte[] validar(byte[] chave) {
        if (chave.length != 32) {
            throw new IllegalStateException("A chave AES tem de ter 256 bits (32 bytes)");
        }
        return chave;
    }

    public byte[] cifrar(byte[] dados) {
        try {
            byte[] iv = new byte[TAMANHO_IV];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, chave, new GCMParameterSpec(TAMANHO_TAG_BITS, iv));
            byte[] cifrado = c.doFinal(dados);
            return ByteBuffer.allocate(MAGIA.length + iv.length + cifrado.length).put(MAGIA).put(iv).put(cifrado).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao cifrar", e);
        }
    }

    public byte[] decifrar(byte[] dados) {
        if (!estaCifrado(dados)) {
            return dados;
        }
        try {
            byte[] iv = Arrays.copyOfRange(dados, MAGIA.length, MAGIA.length + TAMANHO_IV);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, chave, new GCMParameterSpec(TAMANHO_TAG_BITS, iv));
            return c.doFinal(dados, MAGIA.length + TAMANHO_IV, dados.length - MAGIA.length - TAMANHO_IV);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("O ficheiro está corrompido ou a chave não é a correta", e);
        }
    }

    public static boolean estaCifrado(byte[] inicio) {
        return inicio.length >= SOBRECARGA && Arrays.equals(Arrays.copyOf(inicio, MAGIA.length), MAGIA);
    }
}
