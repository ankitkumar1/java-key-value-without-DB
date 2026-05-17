package com.ankit.kvstore;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

// Not Put or set. since the key-value will be updated weekly by an event.
public class KvService {

    private final Map<String, Long> keyOffsetMap;
    private final String indexedFilePath;

    public KvService(String indexedFilePath){
        this.indexedFilePath = indexedFilePath;
        this.keyOffsetMap = new LinkedHashMap<>();
        this.loadIndex();
    }

    public String get(String key) {
        if(!keyOffsetMap.containsKey(key)){
            return null;
        }
        try(RandomAccessFile raf = new RandomAccessFile(indexedFilePath, "r")){
            raf.seek(keyOffsetMap.get(key));

            ByteArrayOutputStream baof = new ByteArrayOutputStream();
            int b;
            while((b = raf.read()) != -1 && b != '\n'){
                baof.write(b);
            }
            return baof.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void loadIndex() {
        try(RandomAccessFile raf = new RandomAccessFile(indexedFilePath, "r")){
            raf.seek(0);
            long keySectionOffset = raf.readLong();
            long keySectionSize = raf.readLong();

            System.out.println("=== HEADER ===");
            System.out.printf("Key Section Offset = %d ", keySectionOffset);
            System.out.println();
            System.out.printf("Key Section Size = %d ", keySectionSize);
            System.out.println();

            System.out.println("=== KEYS ===");
            raf.seek(keySectionOffset);
            long end = keySectionOffset + keySectionSize;
            while(raf.getFilePointer() < end){
                int keyLength = raf.readUnsignedByte();
                byte[] keyByte = new byte[keyLength];
                raf.readFully(keyByte);
                String key = new String(keyByte, StandardCharsets.UTF_8);
                long valueOffset = raf.readLong();
                keyOffsetMap.put(key, valueOffset);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        //System.out.println(keyOffsetMap);
    }


}
