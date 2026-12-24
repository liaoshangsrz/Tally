import test from 'node:test'
import assert from 'node:assert/strict'
import { normalizeFlag, billFlagState, billFlagPayload } from '../src/utils/billFlags.js'

test('打开已有账单时回填 0/1 开关', () => {
  assert.deepEqual(billFlagState({ inBudget: 0, countFlow: 1 }), { inBudget: false, countFlow: true })
  assert.deepEqual(billFlagState({ inBudget: 1, countFlow: 0 }), { inBudget: true, countFlow: false })
  assert.deepEqual(billFlagState({ inBudget: 0, countFlow: 0 }), { inBudget: false, countFlow: false })
})

test('布尔、字符串与缺失值都能归一', () => {
  assert.equal(normalizeFlag(false), false)
  assert.equal(normalizeFlag(true), true)
  assert.equal(normalizeFlag('false'), false)
  assert.equal(normalizeFlag('true'), true)
  assert.equal(normalizeFlag('0'), false)
  assert.equal(normalizeFlag('1'), true)
  assert.equal(normalizeFlag(undefined), true)
  assert.equal(normalizeFlag(null), true)
})

test('保存时按真实布尔值提交', () => {
  assert.deepEqual(billFlagPayload({ inBudget: false, countFlow: true }), { inBudget: false, countFlow: true })
  assert.deepEqual(billFlagPayload({ inBudget: 0, countFlow: 0 }), { inBudget: false, countFlow: false })
})
