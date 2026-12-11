/**
 * 试卷分组标题显示名
 * 优先使用试卷自定义的分组名；当分组名为空或为系统默认的「试题列表N」时，
 * 改用该组首题的题型名（如「单选题」「多选题」），保证考试页、答卷明细页、答题卡三处显示一致。
 *
 * @param {Object} group 试卷分组（含 groupName、questions）
 * @param {Number} index 分组下标（从 0 开始）
 * @param {Array} questionTypeDict question_type 字典数据
 * @returns {String} 用于显示的分组标题
 */
export function groupDisplayName(group, index, questionTypeDict) {
  const name = ((group && group.groupName) || '').trim()
  // 自定义名称直接使用；仅默认名「试题列表N」或空名才回退到题型
  if (name && !/^试题列表\d*$/.test(name)) {
    return name
  }
  const first = group && (group.questions || [])[0]
  const dict = questionTypeDict || []
  const matched = first && dict.find(d => String(d.value) === String(first.questionType))
  if (matched && matched.label) {
    return matched.label
  }
  return '试题列表' + (index + 1)
}
