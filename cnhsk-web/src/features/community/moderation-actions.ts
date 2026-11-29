import { validateText } from './interaction-validation'
import type { ReportDecision, ReportTargetType } from './types'

export function makeReportDecision(
  targetKind: ReportTargetType,
  decision: string,
  note: string,
  contentAction: string,
): ReportDecision | undefined {
  if (validateText(note, 1000) || (decision !== 'ACTION' && decision !== 'REJECT')) return undefined
  if (decision === 'ACTION') {
    if (contentAction !== 'HIDE' && contentAction !== 'DELETE') return undefined
    return targetKind === 'COMMENT'
      ? { decision, note: note.trim(), commentAction: contentAction }
      : { decision, note: note.trim(), postAction: contentAction }
  }
  return { decision, note: note.trim() }
}
