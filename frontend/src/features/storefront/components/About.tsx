import { useEffect, useRef, useState } from 'react';
import { motion, useInView, useReducedMotion } from 'framer-motion';
import { millStats } from '../data';

const photos = [
  {
    src: 'https://images.unsplash.com/photo-1500382017468-9049fed747ef?auto=format&fit=crop&w=900&q=82',
    alt: 'Golden field ready for harvest',
    label: 'Grown close to home',
    className: 'mill-photo--field',
  },
  {
    src: 'https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=900&q=82',
    alt: 'Freshly harvested rice grains',
    label: 'Every grain matters',
    className: 'mill-photo--rice',
  },
  {
    src: 'https://images.unsplash.com/photo-1523742818514-7a2c6e8d55f1?auto=format&fit=crop&w=900&q=82',
    alt: 'Farmers working together in a field',
    label: 'Made by many hands',
    className: 'mill-photo--farmers',
  },
];

function CountUp({ value, suffix }: { value: number; suffix: string }) {
  const ref = useRef<HTMLSpanElement>(null);
  const isInView = useInView(ref, { once: true, amount: 0.7 });
  const reduceMotion = useReducedMotion();
  const [count, setCount] = useState(reduceMotion ? value : 0);

  useEffect(() => {
    if (!isInView) return;
    if (reduceMotion) {
      setCount(value);
      return;
    }

    let frame = 0;
    const duration = 1100;
    const start = performance.now();
    const animateCount = (now: number) => {
      const progress = Math.min((now - start) / duration, 1);
      setCount(Math.round(value * (1 - (1 - progress) ** 3)));
      if (progress < 1) frame = requestAnimationFrame(animateCount);
    };
    frame = requestAnimationFrame(animateCount);
    return () => cancelAnimationFrame(frame);
  }, [isInView, reduceMotion, value]);

  return <span ref={ref}>{count}{suffix}</span>;
}

export function About() {
  const reduceMotion = useReducedMotion();

  return (
    <section className="about-section page-gutter" id="about">
      <div className="about-heading">
        <span className="hand-label">a little about us <span aria-hidden="true">♡</span></span>
        <h2>Meet the mill<br />behind <em>the meal.</em></h2>
        <p>We’re a local mill with a simple promise: treat good grain well, and it’ll find its way to good homes.</p>
        <a className="text-link" href="#footer">Say hello to our mill <span aria-hidden="true">→</span></a>
      </div>
      <div className="about-gallery">
        {photos.map((photo, index) => (
          <motion.figure
            className={`mill-photo ${photo.className}`}
            key={photo.alt}
            initial={reduceMotion ? false : { opacity: 0, y: 24, rotate: index === 1 ? 0 : index === 0 ? -2 : 2 }}
            whileInView={{ opacity: 1, y: 0, rotate: index === 1 ? 0 : index === 0 ? -2 : 2 }}
            viewport={{ once: true, amount: 0.25 }}
            transition={{ duration: 0.55, delay: reduceMotion ? 0 : index * 0.09 }}
          >
            <img src={photo.src} alt={photo.alt} loading="lazy" />
            <figcaption>{photo.label}</figcaption>
          </motion.figure>
        ))}
        <span className="gallery-doodle" aria-hidden="true">✳</span>
      </div>
      <div className="stats-row" aria-label="Mill at a glance">
        {millStats.map((stat) => (
          <div className="stat" key={stat.label}>
            <strong><CountUp value={stat.value} suffix={stat.suffix} /></strong>
            <span>{stat.label}</span>
          </div>
        ))}
      </div>
      <p className="stats-note">Sample figures — replace with your mill’s verified numbers.</p>
    </section>
  );
}
