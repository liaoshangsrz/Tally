/** 账单标签统一按英文逗号存，前端展示用顿号分隔 */
export function tagList(raw) {
  if (Array.isArray(raw)) return raw.map((s) => String(s || '').trim()).filter(Boolean)
  return String(raw || '').split(',').map((s) => s.trim()).filter(Boolean)
}

export function joinTags(list) {
  return (list || []).map((s) => String(s || '').trim()).filter(Boolean).join(',')
}

export function hasTag(raw, name) {
  return tagList(raw).includes(name)
}

export function tagLabel(raw) {
  return tagList(raw).join('、')
}

export function renameTag(raw, from, to) {
  const list = tagList(raw)
  let hit = false
  const next = list.map((t) => {
    if (t === from) { hit = true; return to }
    return t
  })
  return hit ? joinTags(next) : joinTags(list)
}
