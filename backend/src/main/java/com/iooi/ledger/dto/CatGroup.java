package com.iooi.ledger.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 一级分类 + 它的二级列表，给前端九宫格与二级气泡用。
 */
@Data
public class CatGroup {

    private String key;
    private String name;
    private List<Sub> subs = new ArrayList<>();

    @Data
    public static class Sub {
        private String key;
        private String name;

        public Sub(String key, String name) {
            this.key = key;
            this.name = name;
        }
    }
}
