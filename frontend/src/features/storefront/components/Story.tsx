import { useRef } from 'react';
import { motion, useReducedMotion, useScroll, useTransform } from 'framer-motion';
import { GrainIllustration } from './GrainIllustration';

export function Story() {
  const sectionRef = useRef<HTMLElement>(null);
  const reduceMotion = useReducedMotion();
  const { scrollYProgress } = useScroll({
    target: sectionRef,
    offset: ['start start', 'end end'],
  });
  const rawOpacity = useTransform(scrollYProgress, [0, 0.42, 0.56], [1, 1, 0]);
  const boiledOpacity = useTransform(scrollYProgress, [0.42, 0.58, 1], [0, 1, 1]);
  const grainRotate = useTransform(scrollYProgress, [0, 1], [-13, 14]);
  const grainScale = useTransform(scrollYProgress, [0, 1], [0.88, 1.08]);

  return (
    <section className="story-section" id="story" ref={sectionRef}>
      <div className="story-sticky">
        <div className="story-intro">
          <span className="hand-label">meet the rice <span aria-hidden="true">✳</span></span>
          <h2>Two grains,<br /><span>same good rice.</span></h2>
          <p>One little grain, two lovely ways to bring everyone to the table.</p>
        </div>
        <div className="story-grain">
          <motion.div
            className="story-grain__image"
            style={reduceMotion ? undefined : { rotate: grainRotate, scale: grainScale }}
          >
            <GrainIllustration />
          </motion.div>
          <motion.div className="story-grain__word story-grain__word--raw" style={reduceMotion ? undefined : { opacity: rawOpacity }}>
            RAW
          </motion.div>
          <motion.div className="story-grain__word story-grain__word--boiled" style={reduceMotion ? undefined : { opacity: boiledOpacity }}>
            BOILED
          </motion.div>
          <span className="grain-caption">ONE GRAIN, MANY GOOD THINGS</span>
        </div>
        <div className="story-aside">
          <span className="story-aside__number">01 / 02</span>
          <p>Different process,<br /><strong>same honest quality.</strong></p>
          <a href="#pick">Find your favourite <span aria-hidden="true">↘</span></a>
        </div>
        <div className="story-scroll-note">KEEP GOING TO MEET THE OTHER GRAIN ↓</div>
      </div>
    </section>
  );
}
