import { fireEvent, render, screen } from '@testing-library/react'
import { expect, it } from 'vitest'

import { WordPicture } from './WordPicture'

it('shows nothing without a picture or when it cannot be loaded, and tries a new one', () => {
  const { rerender } = render(<WordPicture alt="Ảnh minh hoạ 苹果" src={null} />)
  expect(screen.queryByRole('img')).not.toBeInTheDocument()

  rerender(<WordPicture alt="Ảnh minh hoạ 苹果" src="https://img.test/old.jpg" />)
  fireEvent.error(screen.getByRole('img', { name: 'Ảnh minh hoạ 苹果' }))
  expect(screen.queryByRole('img')).not.toBeInTheDocument()

  rerender(<WordPicture alt="Ảnh minh hoạ 苹果" src="https://img.test/new.jpg" />)
  expect(screen.getByRole('img')).toHaveAttribute('src', 'https://img.test/new.jpg')
})
