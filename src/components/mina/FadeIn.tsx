import React from 'react';
import { motion } from 'framer-motion';

type MotionTag = 'div' | 'section' | 'header' | 'nav' | 'h1' | 'h2' | 'p' | 'article' | 'span';

interface FadeInProps {
  children: React.ReactNode;
  delay?: number;
  duration?: number;
  x?: number;
  y?: number;
  as?: MotionTag;
  className?: string;
  style?: React.CSSProperties;
}

const MOTION_TAGS = {
  div: motion.create('div'),
  section: motion.create('section'),
  header: motion.create('header'),
  nav: motion.create('nav'),
  h1: motion.create('h1'),
  h2: motion.create('h2'),
  p: motion.create('p'),
  article: motion.create('article'),
  span: motion.create('span'),
};

export function FadeIn({
  children,
  delay = 0,
  duration = 0.7,
  x = 0,
  y = 30,
  as = 'div',
  className,
  style,
}: FadeInProps) {
  const Component = MOTION_TAGS[as];
  return (
    <Component
      className={className}
      style={style}
      initial={{ opacity: 0, x, y }}
      whileInView={{ opacity: 1, x: 0, y: 0 }}
      viewport={{ once: true, margin: '50px', amount: 0 }}
      transition={{ duration, delay, ease: [0.25, 0.1, 0.25, 1] }}
    >
      {children}
    </Component>
  );
}
