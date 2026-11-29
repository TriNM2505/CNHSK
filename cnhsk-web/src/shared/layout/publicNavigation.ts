import { Briefcase, GraduationCap, LayoutGrid, Search, UsersRound } from 'lucide-react'
import type { ComponentType, SVGProps } from 'react'

import type { CurrentUser, RoleCode } from '@/features/auth/types'
import { adminNavigation } from '@/shared/layout/navigation'

export type PublicMenuLink = { label: string; to: string }

export type PublicMenu = {
  columns: readonly { links: readonly PublicMenuLink[]; title: string }[]
  icon: ComponentType<SVGProps<SVGSVGElement>>
  id: string
  label: string
  /** Where clicking the menu's own name goes; the columns open on hover or from the arrow. */
  to: string
  /** Shown under the columns when the links lead to screens behind sign-in. */
  note?: string
}

const aboutMenu: PublicMenu = {
  id: 'about',
  icon: LayoutGrid,
  label: 'Giới thiệu',
  to: '/#gioi-thieu',
  columns: [
    {
      title: 'Về Học Bá',
      links: [
        { label: 'Học Bá Education', to: '/#gioi-thieu' },
        { label: 'Phương pháp đào tạo', to: '/#phuong-phap' },
        { label: 'Cam kết đầu ra', to: '/#cam-ket' },
        { label: 'Cố vấn chuyên môn', to: '/#co-van' },
      ],
    },
    {
      title: 'Khoá học',
      links: [
        { label: 'Học Bá HSK 3.0', to: '/#khoa-hoc' },
        { label: 'Học Bá Chinese', to: '/#khoa-hoc' },
      ],
    },
    {
      title: 'Nền tảng CNHSK',
      links: [{ label: 'Các cách tự luyện', to: '/#luyen-tap' }],
    },
  ],
}

const practiceColumns: PublicMenu['columns'] = [
  {
    title: 'Học mỗi ngày',
    links: [
      { label: 'Từ vựng theo chủ đề', to: '/learn/topics' },
      { label: 'Ngữ pháp', to: '/learn/grammar' },
      { label: 'Phát âm', to: '/learn/listening' },
      { label: 'Luyện nói (giáo viên chấm)', to: '/learn/speaking' },
      { label: 'Chữ Hán', to: '/learn/characters/recognition' },
      { label: 'Học thử không cần tài khoản', to: '/learn/try' },
    ],
  },
  {
    title: 'Luyện thi',
    links: [
      { label: 'Kiểm tra đầu vào', to: '/learn/placement' },
      { label: 'Thi thử HSK', to: '/learn/exams' },
      { label: 'Quiz theo chủ đề', to: '/community/quizzes' },
    ],
  },
  {
    title: 'Hỗ trợ',
    links: [
      { label: 'Chấm bài viết', to: '/grading' },
      { label: 'Dịch câu, đoạn văn', to: '/translate' },
    ],
  },
]

/** A learner's own pages, put ahead of the practice links once signed in. */
const learnerOwnColumn: PublicMenu['columns'][number] = {
  title: 'Của bạn',
  links: [
    { label: 'Bảng học tập', to: '/learn' },
    { label: 'Ôn tập đến hạn', to: '/learn/review' },
    { label: 'Tiến độ học tập', to: '/learn/progress' },
  ],
}

const lookupMenu: PublicMenu = {
  id: 'lookup',
  icon: Search,
  label: 'Tra cứu',
  to: '/translate',
  columns: [
    {
      title: 'Dịch và tra từ Trung – Việt',
      links: [
        { label: 'Tiếng Trung → Tiếng Việt', to: '/translate?type=HANZI' },
        { label: 'Tiếng Việt → Tiếng Trung', to: '/translate?type=MEANING' },
        { label: 'Tra theo pinyin', to: '/translate?type=PINYIN' },
        { label: 'Tra theo bộ thủ, số nét', to: '/translate?type=RADICAL' },
      ],
    },
    {
      title: 'Tài liệu tham khảo',
      links: [{ label: 'Sách HSK', to: '/references/books' }],
    },
  ],
}

const communityMenu: PublicMenu = {
  id: 'community',
  icon: UsersRound,
  label: 'Cộng đồng',
  to: '/community',
  columns: [
    {
      title: 'Cùng học',
      links: [
        { label: 'Bảng tin và vinh danh', to: '/community' },
        { label: 'Cuộc thi', to: '/contests' },
      ],
    },
  ],
}

/** Staff areas in the order the work menu lists them. */
const staffColumns: readonly { role: RoleCode; title: string }[] = [
  { role: 'TEACHER', title: 'Giáo viên' },
  { role: 'CONTENT_EDITOR', title: 'Biên tập nội dung' },
  { role: 'MODERATOR', title: 'Kiểm duyệt' },
  { role: 'ADMIN', title: 'Quản trị' },
]

/** Each staff role the user holds with its pages; a page shared by two roles shows under the first. */
function staffAreas(roles: readonly RoleCode[]) {
  const listed = new Set<string>()
  return staffColumns
    .filter(({ role }) => roles.includes(role))
    .map(({ role, title }) => ({
      role,
      title,
      items: adminNavigation.filter((item) => {
        if (!(item.roles ?? [item.role]).includes(role) || listed.has(item.to)) return false
        listed.add(item.to)
        return true
      }),
    }))
    .filter(({ items }) => items.length > 0)
}

/** One column per staff role, all under the single "Công việc" menu next to the learner menus. */
function workMenu(roles: readonly RoleCode[]): PublicMenu | null {
  const columns = staffAreas(roles).map(({ title, items }) => ({
    title,
    links: items.map(({ label, to }) => ({ label, to })),
  }))
  const first = columns[0]?.links[0]
  return first ? { id: 'work', icon: Briefcase, label: 'Công việc', to: first.to, columns } : null
}

/** Signed-in staff who do not study; they get only their work in the header, without learner menus or the game. */
export function isStaffOnly(user: CurrentUser | null): boolean {
  return Boolean(user && !user.roles.includes('LEARNER') && staffAreas(user.roles).length > 0)
}

/**
 * Staff-only header: with one staff role every page is its own link; with several, one menu per role.
 * A menu without columns is a plain link.
 */
function staffMenus(roles: readonly RoleCode[]): readonly PublicMenu[] {
  const areas = staffAreas(roles)
  if (areas.length === 1) {
    return areas[0]!.items.map(({ icon, label, to }) => ({ id: to, icon, label, to, columns: [] }))
  }
  return areas.map(({ role, title, items }) => ({
    id: role,
    icon: Briefcase,
    label: title,
    to: items[0]!.to,
    columns: [{ title, links: items.map(({ label, to }) => ({ label, to })) }],
  }))
}

/** What the header offers: guests see what they can open, signed-in users also get their own pages. */
export function publicMenusFor(user: CurrentUser | null): readonly PublicMenu[] {
  if (user && isStaffOnly(user)) return staffMenus(user.roles)
  const isLearner = user?.roles.includes('LEARNER') ?? false
  const practiceMenu: PublicMenu = {
    id: 'practice',
    icon: GraduationCap,
    label: 'Luyện tập',
    to: isLearner ? '/learn' : '/learn/topics',
    columns: isLearner ? [learnerOwnColumn, ...practiceColumns] : practiceColumns,
    note: user ? undefined : 'Cần đăng nhập. Chọn một mục, đăng nhập xong bạn vào thẳng mục đó.',
  }
  const work = user ? workMenu(user.roles) : null

  return [aboutMenu, practiceMenu, lookupMenu, communityMenu, ...(work ? [work] : [])]
}
