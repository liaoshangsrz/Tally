package com.iooi.ledger.service;

import com.iooi.ledger.mapper.DataMapper;
import com.iooi.ledger.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 设置里的「删除数据」。
 * 两个粒度：只清账单，或者连配置一起推倒重来（推倒后会重新走一遍新手引导）。
 */
@Service
@RequiredArgsConstructor
public class DataService {

    private final DataMapper dataMapper;
    private final SeedService seedService;
    private final UserMapper userMapper;

    /** 只清记录：账本、分类、账户、标签都留着，用户还能接着记 */
    @Transactional
    public void clearBills(long uid) {
        dataMapper.clearBills(uid);
    }

    /**
     * 重置全部配置，等价于回到刚注册那天。
     * 删除顺序从子表往父表走，免得中途被外键或残留引用绊住；
     * 清完再按模板重新铺一份分类和一本总账本，最后把引导标记拨回 0。
     */
    @Transactional
    public void reset(long uid) {
        dataMapper.clearLedgerCats(uid);
        dataMapper.clearBudgetCats(uid);
        dataMapper.clearBills(uid);
        dataMapper.clearCategories(uid);
        dataMapper.clearTags(uid);
        dataMapper.clearAccounts(uid);
        dataMapper.clearGoals(uid);
        dataMapper.clearScheds(uid);
        dataMapper.clearLedgers(uid);
        dataMapper.clearSettings(uid);

        seedService.initUser(uid);
        userMapper.markOnboarded(uid, 0);
    }
}