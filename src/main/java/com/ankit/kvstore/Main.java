package com.ankit.kvstore;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        String sourceFile = "src/main/resources/bootstrap_dictionary.csv";
        String targetFile = "src/main/resources/targetIndexed.kvs";
        // Only one time needed, and common for any no of KvService instance
        //new Indexer().index(sourceFile, targetFile);

        KvService kvService = new KvService(targetFile);   // single time when application starts

        System.out.println(kvService.get("Docker"));
        System.out.println(kvService.get("GraphQL"));
        System.out.println(kvService.get("DevOps"));

    }
}