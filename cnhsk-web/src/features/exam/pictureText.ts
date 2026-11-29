/** A text made only of emoji stands for a picture, so it is drawn large. */
const EMOJI_ONLY = /^(?:\p{Extended_Pictographic}|\p{Emoji_Modifier}|\u200D|\uFE0F|\u20E3|\s)+$/u
/** The emoji picture that opens a line such as "🐱 猫", drawn large above the rest of the line. */
const LEADING_PICTURE = /^((?:\p{Extended_Pictographic}|\p{Emoji_Modifier}|\u200D|\uFE0F|\u20E3)+)(?:\s+|$)/u
export function pictureLines(text: string) {
  return text.split('\n').flatMap((line) => {
    const match = LEADING_PICTURE.exec(line)
    const picture = match?.[1]
    if (!match || !picture || !/\p{Extended_Pictographic}/u.test(picture)) return [{ picture: false, text: line }]
    const rest = line.slice(match[0].length)
    return rest ? [{ picture: true, text: picture }, { picture: false, text: rest }] : [{ picture: true, text: picture }]
  })
}
export function isEmojiOnly(text: string) {
  return EMOJI_ONLY.test(text) && /\p{Extended_Pictographic}/u.test(text)
}
