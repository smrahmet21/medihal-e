package com.medihale.ajan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

record Gereksinimler(String metin, Map<String, String> kurallar) {

    static Gereksinimler oku(Path dosya) throws IOException {
        String metin = Files.readString(dosya);
        Map<String, String> kurallar = new LinkedHashMap<>();
        Matcher m = Pattern.compile("(?m)^- (G\\d+): (.+?)\\s*$").matcher(metin);
        while (m.find()) {
            kurallar.put(m.group(1), m.group(2));
        }
        if (kurallar.isEmpty()) {
            throw new IOException(dosya + " içinde kural bulunamadı");
        }
        return new Gereksinimler(metin, kurallar);
    }

    Set<String> numaralar() {
        return kurallar.keySet();
    }
}
