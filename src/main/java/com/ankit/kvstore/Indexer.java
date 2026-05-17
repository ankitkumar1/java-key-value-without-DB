package com.ankit.kvstore;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Indexer {

    // key_section_offset : long (8 bytes) + key_section_size : long (8 bytes).
    private static final int HEADER_SIZE = 16;

    /**
     * Source file is the raw file that contains key-value pairs comma separated.
     * After indexing the target file will be in the below format.
     * Header : This section conataons range of keys.
     * Keys   : This section contains all the key in the below format
     *         <Key size><Key><Offset for value>
     * Values : This section contains all the values
     * */
    public void index(String filePath, String targetFile) {
        List<byte[]> keys = new ArrayList<>();
        List<Integer> valueSizes = new ArrayList<>();

        // ===== Phase 1 : Parse and prepare Header and Keys section =======
        try(BufferedReader br = new BufferedReader(new InputStreamReader(
                new FileInputStream(filePath), StandardCharsets.UTF_8))){
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                int comma = line.indexOf(',');
                if(comma < 0){
                    //we can put this line in in failure(not processed) list.
                    continue;
                }
                byte[] key = line.substring(0, comma).getBytes(StandardCharsets.UTF_8);
                if(key.length == 0 || key.length > 255){
                    // Not considering the key as its out of range. we can put it in failure request.
                    continue;
                }
                int valueLength = line.substring(comma+1).getBytes(StandardCharsets.UTF_8).length + 1; // +1 for newline
                valueSizes.add(valueLength);
                keys.add(key);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        if(keys.isEmpty()){
            throw new IllegalArgumentException("CSV file doesn't have any valid entry");
        }

        long keySectionOffset = HEADER_SIZE;
        long keySectionSize = 0;
        for(byte[] key : keys){
            keySectionSize += 1 + key.length + 8; // 1 byte for key size + key size + 8 bytes for value offset
        }

        long valueSectionOffset = keySectionOffset + keySectionSize;
        long[] valueOffsets = new long[keys.size()];
        long cursor = valueSectionOffset;
        for(int i = 0; i < keys.size(); i++){
            valueOffsets[i] = cursor;
            cursor += valueSizes.get(i);
        }

        // ===== Phase 2 : Prepare value section and write to target file. =======
        try(DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(targetFile)))) {
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    new FileInputStream(filePath), StandardCharsets.UTF_8));

            // ==== HEADER SECTION ====
            out.writeLong(keySectionOffset);
            out.writeLong(keySectionSize);

            // ==== KEY SECTION ====
            for(int i=0; i< keys.size(); i++){
                byte[] key = keys.get(i);
                out.writeByte(key.length);
                out.write(key);
                out.writeLong(valueOffsets[i]);
            }

            // ==== VALUE SECTION ====
            String line;
            while((line = br.readLine()) != null){
                line = line.trim();
                if(line.isEmpty()){
                    continue;
                }
                int comma = line.indexOf(',');
                if(comma < 0){
                    continue;
                }
                String value = line.substring(comma+1);
                out.write(value.getBytes(StandardCharsets.UTF_8));
                out.writeByte('\n');
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        System.out.println("====== Indexing completed, Here is summary ======");
        System.out.printf("Wrote %d entries to: %s", keys.size(), targetFile);
        System.out.println();
        System.out.printf("Header  : offset=0, size=%d", HEADER_SIZE);
        System.out.println();
        System.out.printf("Keys    : offset=%d, size=%d", keySectionOffset, keySectionSize);
        System.out.println();
        System.out.printf("Header  : offset=%d, size=%d", valueSectionOffset, cursor - valueSectionOffset);
    }
}
