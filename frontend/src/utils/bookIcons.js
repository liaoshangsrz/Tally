export const BOOK_ICONS = [
  { key: 'bk_main', name: '总账本' },
  { key: 'bk_travel', name: '旅行' },
  { key: 'bk_food', name: '饮食' },
  { key: 'bk_shop', name: '购物' },
  { key: 'bk_family', name: '家庭' },
  { key: 'bk_study', name: '学习' },
  { key: 'bk_gym', name: '健身' },
  { key: 'bk_pet', name: '宠物' },
  { key: 'bk_work', name: '工作' },
  { key: 'bk_renovation', name: '装修' },
  { key: 'bk_gift', name: '人情' },
  { key: 'bk_invest', name: '投资' },
  { key: 'bk_baby', name: '母婴' },
  { key: 'bk_car', name: '车子' },
  { key: 'bk_medical', name: '医疗' },
  { key: 'bk_edu', name: '教育' },
  { key: 'bk_fun', name: '娱乐' },
  { key: 'bk_saving', name: '攒钱' },
  { key: 'bk_wedding', name: '婚礼' },
  { key: 'bk_biz', name: '生意' }
]

export function iconName(key) {
  const one = BOOK_ICONS.find((i) => i.key === key)
  return one ? one.name : '账本'
}
