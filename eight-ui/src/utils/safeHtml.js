import DOMPurify from 'dompurify'

/**
 * 富文本安全渲染：清洗后台录入的 HTML，防止存储型 XSS
 * @param {String} html 原始富文本
 * @returns {String} 清洗后的安全 HTML
 */
export function safeHtml(html) {
  if (!html) return ''
  return DOMPurify.sanitize(String(html), {
    // 允许常见富文本标签，禁止脚本/表单/iframe 等可执行内容
    FORBID_TAGS: ['script', 'style', 'iframe', 'form', 'input', 'button', 'link', 'meta'],
    FORBID_ATTR: ['onerror', 'onload', 'onclick', 'onmouseover', 'onfocus', 'srcdoc']
  })
}

export default safeHtml
