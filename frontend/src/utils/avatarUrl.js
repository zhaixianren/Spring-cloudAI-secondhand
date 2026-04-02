/**
 * 头像地址解析。默认图放在 public/default_avatar.svg，由 Vite 直接提供，
 * 不依赖后端 uploads 目录里是否真有 default_avatar.png（避免 404 导致 el-avatar 空白）。
 */
const DEFAULT_AVATAR = '/default_avatar.svg'

export function resolveAvatarUrl(url) {
  if (url == null || String(url).trim() === '') {
    return DEFAULT_AVATAR
  }
  const u = String(url).trim()
  if (u.startsWith('http://') || u.startsWith('https://')) {
    return u
  }
  const path = u.startsWith('/') ? u : `/uploads/${u}`
  if (path === '/uploads/default_avatar.png' || path.endsWith('/default_avatar.png')) {
    return DEFAULT_AVATAR
  }
  return path
}
