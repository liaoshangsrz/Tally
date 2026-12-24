package com.iooi.ledger.service;

import com.iooi.ledger.common.BizException;
import com.iooi.ledger.mapper.SettingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SettingService {

    private static final String KEY_BUDGET = "budget";
    private static final String KEY_DYN_DAILY = "dynDaily";
    private static final BigDecimal DEFAULT_BUDGET = new BigDecimal("3000");

    private final SettingMapper settingMapper;

    public BigDecimal budget() {
        String v = settingMapper.select(KEY_BUDGET);
        if (v == null || v.trim().isEmpty()) return DEFAULT_BUDGET;
        try {
            return new BigDecimal(v.trim()).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return DEFAULT_BUDGET;
        }
    }

    /** 动态日预算：没存过（老账号）按开启算，和前端默认一致 */
    public boolean dynDaily() {
        String v = settingMapper.select(KEY_DYN_DAILY);
        if (v == null || v.trim().isEmpty()) return true;
        String s = v.trim();
        return !("0".equals(s) || "false".equalsIgnoreCase(s));
    }

    public Map<String, Object> all() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("budget", budget());
        m.put("dynDaily", dynDaily());
        return m;
    }

    @Transactional
    public Map<String, Object> update(Map<String, Object> body) {
        Object b = body == null ? null : body.get("budget");
        if (b != null) {
            BigDecimal v;
            try {
                v = new BigDecimal(String.valueOf(b)).setScale(2, RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                throw new BizException("预算要填数字");
            }
            if (v.signum() <= 0) throw new BizException("预算要大于 0");
            if (v.compareTo(new BigDecimal("1000000")) > 0) throw new BizException("预算别超过 100 万");
            save(KEY_BUDGET, v.toPlainString());
        }
        Object d = body == null ? null : body.get("dynDaily");
        if (d != null) {
            boolean on = d instanceof Boolean ? (Boolean) d : Boolean.parseBoolean(String.valueOf(d));
            save(KEY_DYN_DAILY, on ? "1" : "0");
        }
        return all();
    }

    private void save(String k, String v) {
        if (settingMapper.select(k) == null) {
            settingMapper.insert(k, v);
        } else {
            settingMapper.update(k, v);
        }
    }
}
