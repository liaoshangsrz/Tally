INSERT INTO ledger(name,budget) VALUES('总账本',3000.00),('旅行账本',2000.00);

INSERT INTO budget_cat(ledger_id,cat_key,amount) VALUES(1,'canyin',800.00),(1,'jiaotong',300.00),(1,'gouwu',500.00);

INSERT INTO category(cat_key,cat_name,sub_key,sub_name,kind,sort_no) VALUES
('canyin','餐饮','canyin_kuaican','快餐','pay',1),
('canyin','餐饮','canyin_shaokao','烧烤','pay',2),
('canyin','餐饮','canyin_huoguo','火锅','pay',3),
('canyin','餐饮','canyin_naicha','奶茶','pay',4),
('canyin','餐饮','canyin_kafei','咖啡','pay',5),
('canyin','餐饮','canyin_yinpin','饮品','pay',6),
('canyin','餐饮','canyin_tianpin','甜品','pay',7),
('canyin','餐饮','canyin_shuiguo','水果','pay',8),
('canyin','餐饮','canyin_lingshi','零食','pay',9),
('canyin','餐饮','canyin_shicai','做饭食材','pay',10),
('gouwu','购物','gouwu_fushi','服饰鞋包','pay',11),
('gouwu','购物','gouwu_meizhuang','美妆护肤','pay',12),
('gouwu','购物','gouwu_shuma','数码电器','pay',13),
('gouwu','购物','gouwu_shenghuo','生活用品','pay',14),
('gouwu','购物','gouwu_gehu','个护服务','pay',15),
('gouwu','购物','gouwu_yunfei','运费','pay',16),
('gouwu','购物','gouwu_yan','烟','pay',17),
('jiaotong','交通','jiaotong_gongjiao','公共交通','pay',18),
('jiaotong','交通','jiaotong_dache','打车租车','pay',19),
('jiaotong','交通','jiaotong_yangche','爱车养车','pay',20),
('jiaotong','交通','jiaotong_chengji','城际出行','pay',21),
('zhufang','住房','zhufang_zufang','房租房贷','pay',22),
('zhufang','住房','zhufang_wuye','物业水电','pay',23),
('zhufang','住房','zhufang_huafei','话费网费','pay',24),
('zhufang','住房','zhufang_zhuangxiu','装修','pay',25),
('zhufang','住房','zhufang_weixiu','维修家政','pay',26),
('xiuxian','休闲娱乐','xiuxian_yundong','运动健身','pay',27),
('xiuxian','休闲娱乐','xiuxian_xianxia','线下娱乐','pay',28),
('xiuxian','休闲娱乐','xiuxian_shuzi','数字娱乐','pay',29),
('xiuxian','休闲娱乐','xiuxian_lvyou','旅游度假','pay',30),
('xiuxian','休闲娱乐','xiuxian_shoucang','收藏爱好','pay',31),
('yiliao','医疗健康','yiliao_kanbing','看病买药','pay',32),
('yiliao','医疗健康','yiliao_yimei','医美齿科','pay',33),
('yiliao','医疗健康','yiliao_baojian','保健养生','pay',34),
('yiliao','医疗健康','yiliao_tijian','体检疫苗','pay',35),
('yiliao','医疗健康','yiliao_kangfu','康复陪护','pay',36),
('xuexi','学习办公','xuexi_jiaoyu','教育学费','pay',37),
('xuexi','学习办公','xuexi_zhiye','职业培训','pay',38),
('xuexi','学习办公','xuexi_xingqu','兴趣课程','pay',39),
('xuexi','学习办公','xuexi_tushu','图书文具','pay',40),
('chongwu','宠物','chongwu_shipin','宠物食品','pay',41),
('chongwu','宠物','chongwu_yongpin','宠物用品','pay',42),
('chongwu','宠物','chongwu_yiliao','宠物医疗','pay',43),
('chongwu','宠物','chongwu_fuwu','宠物服务','pay',44),
('muying','母婴','muying_shipin','婴儿食品','pay',45),
('muying','母婴','muying_yongpin','母婴用品','pay',46),
('muying','母婴','muying_fuwu','母婴服务','pay',47),
('zijin','资金往来','zijin_huankuan','还款','pay',48),
('zijin','资金往来','zijin_renqing','人情往来','pay',49),
('baoxian','保险理财','baoxian_zhichu','保险支出','pay',50),
('baoxian','保险理财','baoxian_touzi','投资理财','pay',51),
('zhiye','职业收入','zhiye_gongzi','基本工资','inc',52),
('zhiye','职业收入','zhiye_jiangjin','绩效奖金','inc',53),
('zhiye','职业收入','zhiye_jintie','津贴补助','inc',54),
('jingying','经营收入','jingying_geti','个体经营','inc',55),
('jingying','经营收入','jingying_fuye','副业兼职','inc',56),
('jingying','经营收入','jingying_ziyou','自由职业','inc',57),
('touzi','保险理财','touzi_shouru','投资收入','inc',58),
('touzi','保险理财','touzi_lipei','保险理赔','inc',59),
('touzi','保险理财','touzi_zujin','租金收入','inc',60),
('haoyun','好运收入','haoyun_caipiao','彩票中奖','inc',61),
('haoyun','好运收入','haoyun_qipai','棋牌收入','inc',62),
('zijin_shou','资金往来','zijin_shou_tuikuan','退款返现','inc',63),
('zijin_shou','资金往来','zijin_shou_huanqian','他人还款','inc',64),
('zijin_shou','资金往来','zijin_shou_renqing','人情往来','inc',65),
('zijin_shou','资金往来','zijin_shou_tuishui','退税收入','inc',66);

-- 账单不再预置：空库启动是干净的一本账，演示数据用 .tools\data3.js 现生成


INSERT INTO tag(name,color) VALUES('可报销','#F0A93B'),('必要支出','#7B6CF6'),('冲动消费','#E5687A');

INSERT INTO account(name,type,category,icon,card_type,liability,starred,open_balance,sort_no) VALUES
('微信','wechat','fund','wechat',NULL,0,0,1200.00,1),
('支付宝','alipay','fund','alipay',NULL,0,0,860.50,2),
('现金','cash','fund','cash','现金',0,0,300.00,3);

INSERT INTO setting(k,v) VALUES('budget','3000');

INSERT INTO goal(name,target,saved,deadline) VALUES('寒假回家机票',1500.00,520.00,'2027-01-15'),('换台显示器',1200.00,240.00,'2027-03-01');

INSERT INTO sched(name,cat_key,cat_name,sub_key,sub_name,amount,expense,account,day_of_month,enabled,ledger_id,last_run) VALUES
('房租','zhufang','住房','zhufang_zufang','房租房贷',900.00,1,'微信',1,0,1,NULL),
('话费网费','zhufang','住房','zhufang_huafei','话费网费',59.00,1,'微信',4,0,1,NULL);


