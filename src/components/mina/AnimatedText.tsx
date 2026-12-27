import React from 'react';
import { motion, useScroll, useTransform, type MotionValue } from 'framer-motion';

interface AnimatedTextProps {
  text: string;
  className?: string;
  style?: React.CSSProperties;
}

function Character({
  char,
  progress,
  range,
}: {
  char: string;
  progress: MotionValue<number>;
  range: [number, number];
}) {
  const opacity = useTransform(progress, range, [0.2, 1]);
  return (
    <span className="relative inline">
      <span className="invisible">{char}</span>
      <motion.span className="absolute left-0 top-0" style={{ opacity }}>
        {char}
      </motion.span>
    </span>
  );
}

export function AnimatedText({ text, className, style }: AnimatedTextProps) {
  const ref = React.useRef<HTMLParagraphElement | null>(null);
  const { scrollYProgress } = useScroll({
    target: ref,
    offset: ['start 0.8', 'end 0.2'],
  });

  const words = React.useMemo(() => text.split(' '), [text]);
  const totalChars = text.length;
  let runningIndex = 0;

  return (
    <p ref={ref} className={className} style={style}>
      {words.map((word, wIdx) => {
        const wordStart = runningIndex;
        runningIndex += word.length + 1;
        return (
          <React.Fragment key={`${word}-${wIdx}`}>
            <span className="inline-block whitespace-nowrap">
              {Array.from(word).map((ch, cIdx) => {
                const start = (wordStart + cIdx) / totalChars;
                const end = start + 1 / totalChars;
                return (
                  <Character
                    key={`${wIdx}-${cIdx}`}
                    char={ch}
                    progress={scrollYProgress}
                    range={[start, Math.min(1, end)]}
                  />
                );
              })}
            </span>
            {wIdx < words.length - 1 ? ' ' : null}
          </React.Fragment>
        );
      })}
    </p>
  );
}
