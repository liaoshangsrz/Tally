package com.iooi.ledger.controller;

import com.iooi.ledger.common.R;
import com.iooi.ledger.dto.BillForm;
import com.iooi.ledger.dto.MonthSummary;
import com.iooi.ledger.entity.Bill;
import com.iooi.ledger.service.BillService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    @GetMapping
    public R<List<Bill>> list(@RequestParam(defaultValue = "0") int year,
                              @RequestParam(defaultValue = "0") int month,
                              @RequestParam(required = false) Long ledger) {
        return R.ok(billService.list(normalizeYear(year), normalizeMonth(month), ledger));
    }

    @GetMapping("/summary")
    public R<MonthSummary> summary(@RequestParam(defaultValue = "0") int year,
                                   @RequestParam(defaultValue = "0") int month,
                                   @RequestParam(required = false) Long ledger) {
        return R.ok(billService.summary(normalizeYear(year), normalizeMonth(month), ledger));
    }

    @GetMapping("/category-stat")
    public R<List<Map<String, Object>>> categoryStat(@RequestParam(defaultValue = "0") int year,
                                                     @RequestParam(defaultValue = "0") int month,
                                                     @RequestParam(required = false) Long ledger) {
        return R.ok(billService.catStat(normalizeYear(year), normalizeMonth(month), ledger));
    }

    @GetMapping("/months")
    public R<List<String>> months(@RequestParam(required = false) Long ledger) {
        return R.ok(billService.months(ledger));
    }

    /** 统计页：按日期区间取账单，前端自己聚合月/年/自定义 */
    @GetMapping("/range")
    public R<List<Bill>> range(@RequestParam(required = false) String from,
                               @RequestParam(required = false) String to,
                               @RequestParam(required = false) Long ledger) {
        return R.ok(billService.range(from, to, ledger));
    }

    @PostMapping
    public R<Bill> create(@RequestBody @Valid BillForm form) {
        return R.ok(billService.create(form));
    }

    @PutMapping("/{id}")
    public R<Bill> update(@PathVariable Long id, @RequestBody @Valid BillForm form) {
        return R.ok(billService.update(id, form));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        billService.delete(id);
        return R.ok();
    }

    /** 导出本月 CSV，前端直接存文件 */
    @GetMapping(value = "/export", produces = "text/csv;charset=UTF-8")
    public String export(@RequestParam(defaultValue = "0") int year,
                         @RequestParam(defaultValue = "0") int month,
                         @RequestParam(required = false) Long ledger) {
        return billService.exportCsv(normalizeYear(year), normalizeMonth(month), ledger);
    }

    /** 导入 JSON：账单数组或导出文件里的 bills 数组都能吃 */
    @PostMapping("/import")
    public R<Map<String, Object>> importBills(@RequestBody Map<String, Object> body,
                                              @RequestParam(required = false) Long ledger) {
        Object raw = body == null ? null : body.get("bills");
        List<Map<String, Object>> rows = new java.util.ArrayList<>();
        if (raw instanceof List) {
            for (Object o : (List<?>) raw) {
                if (o instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> m = (Map<String, Object>) o;
                    rows.add(m);
                }
            }
        }
        return R.ok(billService.importBills(rows, ledger));
    }

    private int normalizeYear(int year) {
        return year > 0 ? year : java.time.LocalDate.now().getYear();
    }

    private int normalizeMonth(int month) {
        return month >= 1 && month <= 12 ? month : java.time.LocalDate.now().getMonthValue();
    }
}
