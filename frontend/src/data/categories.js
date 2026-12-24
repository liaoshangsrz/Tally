// 真身在后端 category 表；这里的常量只是接口没拉回来时的兜底
// 用 reactive 包一层，setCats() 覆盖后所有引用 CATS.pay / CATS.inc 的组件自动跟着更新
import { reactive } from 'vue'

export const CATS = reactive({
  pay: [
    { key: 'canyin', name: '餐饮', subs: [{ key: 'canyin_kuaican', name: '快餐' }, { key: 'canyin_shaokao', name: '烧烤' }, { key: 'canyin_huoguo', name: '火锅' }, { key: 'canyin_naicha', name: '奶茶' }, { key: 'canyin_kafei', name: '咖啡' }, { key: 'canyin_yinpin', name: '饮品' }, { key: 'canyin_tianpin', name: '甜品' }, { key: 'canyin_shuiguo', name: '水果' }, { key: 'canyin_lingshi', name: '零食' }, { key: 'canyin_shicai', name: '做饭食材' }] },
    { key: 'gouwu', name: '购物', subs: [{ key: 'gouwu_fushi', name: '服饰鞋包' }, { key: 'gouwu_meizhuang', name: '美妆护肤' }, { key: 'gouwu_shuma', name: '数码电器' }, { key: 'gouwu_shenghuo', name: '生活用品' }, { key: 'gouwu_gehu', name: '个护服务' }, { key: 'gouwu_yunfei', name: '运费' }, { key: 'gouwu_yan', name: '烟' }] },
    { key: 'jiaotong', name: '交通', subs: [{ key: 'jiaotong_gongjiao', name: '公共交通' }, { key: 'jiaotong_dache', name: '打车租车' }, { key: 'jiaotong_yangche', name: '爱车养车' }, { key: 'jiaotong_chengji', name: '城际出行' }] },
    { key: 'zhufang', name: '住房', subs: [{ key: 'zhufang_zufang', name: '房租房贷' }, { key: 'zhufang_wuye', name: '物业水电' }, { key: 'zhufang_huafei', name: '话费网费' }, { key: 'zhufang_zhuangxiu', name: '装修' }, { key: 'zhufang_weixiu', name: '维修家政' }] },
    { key: 'xiuxian', name: '休闲娱乐', subs: [{ key: 'xiuxian_yundong', name: '运动健身' }, { key: 'xiuxian_xianxia', name: '线下娱乐' }, { key: 'xiuxian_shuzi', name: '数字娱乐' }, { key: 'xiuxian_lvyou', name: '旅游度假' }, { key: 'xiuxian_shoucang', name: '收藏爱好' }] },
    { key: 'yiliao', name: '医疗健康', subs: [{ key: 'yiliao_kanbing', name: '看病买药' }, { key: 'yiliao_yimei', name: '医美齿科' }, { key: 'yiliao_baojian', name: '保健养生' }, { key: 'yiliao_tijian', name: '体检疫苗' }, { key: 'yiliao_kangfu', name: '康复陪护' }] },
    { key: 'xuexi', name: '学习办公', subs: [{ key: 'xuexi_jiaoyu', name: '教育学费' }, { key: 'xuexi_zhiye', name: '职业培训' }, { key: 'xuexi_xingqu', name: '兴趣课程' }, { key: 'xuexi_tushu', name: '图书文具' }] },
    { key: 'chongwu', name: '宠物', subs: [{ key: 'chongwu_shipin', name: '宠物食品' }, { key: 'chongwu_yongpin', name: '宠物用品' }, { key: 'chongwu_yiliao', name: '宠物医疗' }, { key: 'chongwu_fuwu', name: '宠物服务' }] },
    { key: 'muying', name: '母婴', subs: [{ key: 'muying_shipin', name: '婴儿食品' }, { key: 'muying_yongpin', name: '母婴用品' }, { key: 'muying_fuwu', name: '母婴服务' }] },
    { key: 'zijin', name: '资金往来', subs: [{ key: 'zijin_huankuan', name: '还款' }, { key: 'zijin_renqing', name: '人情往来' }] },
    { key: 'baoxian', name: '保险理财', subs: [{ key: 'baoxian_zhichu', name: '保险支出' }, { key: 'baoxian_touzi', name: '投资理财' }] }
  ],
  inc: [
    { key: 'zhiye', name: '职业收入', subs: [{ key: 'zhiye_gongzi', name: '基本工资' }, { key: 'zhiye_jiangjin', name: '绩效奖金' }, { key: 'zhiye_jintie', name: '津贴补助' }] },
    { key: 'jingying', name: '经营收入', subs: [{ key: 'jingying_geti', name: '个体经营' }, { key: 'jingying_fuye', name: '副业兼职' }, { key: 'jingying_ziyou', name: '自由职业' }] },
    { key: 'touzi', name: '保险理财', subs: [{ key: 'touzi_shouru', name: '投资收入' }, { key: 'touzi_lipei', name: '保险理赔' }, { key: 'touzi_zujin', name: '租金收入' }] },
    { key: 'zijin_shou', name: '资金往来', subs: [{ key: 'zijin_shou_tuikuan', name: '退款返现' }, { key: 'zijin_shou_huanqian', name: '他人还款' }, { key: 'zijin_shou_renqing', name: '人情往来' }, { key: 'zijin_shou_tuishui', name: '退税收入' }] },
    { key: 'ershou', name: '二手买卖', subs: [] },
    { key: 'haoyun', name: '好运收入', subs: [{ key: 'haoyun_caipiao', name: '彩票中奖' }, { key: 'haoyun_qipai', name: '棋牌收入' }] },
    { key: 'shenghuo', name: '生活费', subs: [] },
    { key: 'qita_shouru', name: '其他收入', subs: [] }
  ]
})

/** 接口返回的分类树整体覆盖进来：只在整棵都拿到时换，避免半棵树把界面刷空 */
export function setCats(tree) {
  if (!tree) return
  if (Array.isArray(tree.pay) && tree.pay.length) CATS.pay = tree.pay
  if (Array.isArray(tree.inc) && tree.inc.length) CATS.inc = tree.inc
}

/** 按 subKey 反查：明细/汇总都要用它把 key 翻成中文名 */
export function findSub(subKey, kind) {
  const groups = kind ? CATS[kind] || [] : [...CATS.pay, ...CATS.inc]
  for (const g of groups) {
    const hit = (g.subs || []).find((s) => s.key === subKey)
    if (hit) return { ...hit, catKey: g.key, catName: g.name }
  }
  return null
}
