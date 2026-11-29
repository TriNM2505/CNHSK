import { useState } from 'react'

export interface WordPictureProps {
  /** Empty when the picture only repeats the text next to it. */
  alt?: string
  className?: string
  src?: string | null
}

/** Picture of a word; nothing is shown when there is none or it cannot be loaded. */
export function WordPicture({ alt = '', className = '', src }: WordPictureProps) {
  const [failed, setFailed] = useState<string>()
  if (!src || failed === src) return null
  return (
    <img
      alt={alt}
      className={`rounded-md border border-line bg-surface object-contain ${className}`}
      loading="lazy"
      onError={() => setFailed(src)}
      src={src}
    />
  )
}
