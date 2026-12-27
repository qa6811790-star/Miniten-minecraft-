import React from 'react';
import { motion, useScroll, useTransform } from 'framer-motion';
import { ArrowLeft, X, Mail, Check } from 'lucide-react';
import {
  MINA_ABOUT_DECOR,
  MINA_MARQUEE_URLS,
  MINA_PROJECTS,
  MINA_SERVICES,
  type MinaProjectItem,
} from '../../data/minaData';
import { FadeIn } from './FadeIn';
import { Magnet } from './Magnet';
import { AnimatedText } from './AnimatedText';
import { ContactButton, LiveProjectButton } from './MinaButtons';
import { LivingPortrait } from './LivingPortrait';

interface MinaPortfolioProps {
  onBackToLauncher?: () => void;
}

export function MinaPortfolio({ onBackToLauncher }: MinaPortfolioProps) {
  const [contactHovered, setContactHovered] = React.useState(false);
  const [contactOpen, setContactOpen] = React.useState(false);
  const [activeProject, setActiveProject] = React.useState<MinaProjectItem | null>(null);
  const [sent, setSent] = React.useState(false);
  const [formState, setFormState] = React.useState({ name: '', email: '', message: '' });

  React.useEffect(() => {
    const prevTitle = document.title;
    document.title = 'Mina -- 3D Creator';
    return () => {
      document.title = prevTitle;
    };
  }, []);

  React.useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setContactOpen(false);
        setActiveProject(null);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!formState.name.trim() || !formState.email.trim()) return;
    setSent(true);
    setTimeout(() => {
      setSent(false);
      setContactOpen(false);
      setFormState({ name: '', email: '', message: '' });
    }, 1500);
  };

  return (
    <div className="mina-portfolio relative w-full">
      {onBackToLauncher && (
        <button
          type="button"
          onClick={onBackToLauncher}
          className="fixed bottom-5 right-5 z-50 inline-flex items-center gap-2 rounded-full border border-[#D7E2EA]/35 bg-[#0C0C0C]/90 px-4 py-2 text-xs font-medium uppercase tracking-wider text-[#D7E2EA] backdrop-blur-md transition-colors hover:border-[#D7E2EA] hover:bg-[#1a1a1a] cursor-pointer"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Miniten
        </button>
      )}

      <HeroSection
        contactHovered={contactHovered}
        onContactHover={setContactHovered}
        onOpenContact={() => setContactOpen(true)}
      />
      <MarqueeSection />
      <AboutSection
        onContactHover={setContactHovered}
        onOpenContact={() => setContactOpen(true)}
      />
      <ServicesSection />
      <ProjectsSection onOpenProject={setActiveProject} />

      {/* Contact Dialog */}
      {contactOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="mina-contact-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-sm"
          onClick={() => setContactOpen(false)}
        >
          <div
            className="relative w-full max-w-md rounded-3xl border border-[#D7E2EA]/30 bg-[#111111] p-7 text-[#D7E2EA] shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={() => setContactOpen(false)}
              aria-label="Close contact dialog"
              className="absolute right-5 top-5 rounded-full p-2 text-[#D7E2EA]/70 hover:bg-white/10 hover:text-white cursor-pointer"
            >
              <X className="h-5 w-5" />
            </button>

            <h3 id="mina-contact-title" className="text-2xl font-black uppercase tracking-tight">
              Let&apos;s Work Together
            </h3>
            <p className="mt-1 text-sm font-light text-[#D7E2EA]/70">
              Share your 3D modeling, rendering, motion, branding, or web project idea.
            </p>

            {sent ? (
              <div className="mt-6 flex flex-col items-center gap-3 py-8 text-center">
                <Check className="h-10 w-10 text-[#BBCCD7]" />
                <p className="text-lg font-medium uppercase tracking-wide">Message Prepared</p>
                <p className="text-xs text-[#D7E2EA]/65">
                  Thank you, {formState.name}. Mina&apos;s preview inbox received your brief.
                </p>
              </div>
            ) : (
              <form onSubmit={handleSubmit} className="mt-6 flex flex-col gap-4">
                <label className="flex flex-col gap-1.5 text-xs uppercase tracking-wider text-[#D7E2EA]/80">
                  Name
                  <input
                    required
                    type="text"
                    value={formState.name}
                    onChange={(e) => setFormState((s) => ({ ...s, name: e.target.value }))}
                    placeholder="Your name"
                    className="rounded-xl border border-[#D7E2EA]/25 bg-[#0C0C0C] px-4 py-3 text-sm text-white placeholder:text-white/30 focus:border-[#BBCCD7] focus:outline-none"
                  />
                </label>
                <label className="flex flex-col gap-1.5 text-xs uppercase tracking-wider text-[#D7E2EA]/80">
                  Email
                  <input
                    required
                    type="email"
                    value={formState.email}
                    onChange={(e) => setFormState((s) => ({ ...s, email: e.target.value }))}
                    placeholder="you@studio.com"
                    className="rounded-xl border border-[#D7E2EA]/25 bg-[#0C0C0C] px-4 py-3 text-sm text-white placeholder:text-white/30 focus:border-[#BBCCD7] focus:outline-none"
                  />
                </label>
                <label className="flex flex-col gap-1.5 text-xs uppercase tracking-wider text-[#D7E2EA]/80">
                  Brief
                  <textarea
                    rows={3}
                    value={formState.message}
                    onChange={(e) => setFormState((s) => ({ ...s, message: e.target.value }))}
                    placeholder="Tell me about timeline, deliverables, and style..."
                    className="rounded-xl border border-[#D7E2EA]/25 bg-[#0C0C0C] px-4 py-3 text-sm text-white placeholder:text-white/30 focus:border-[#BBCCD7] focus:outline-none resize-none"
                  />
                </label>
                <button
                  type="submit"
                  className="mina-contact-btn mt-2 inline-flex items-center justify-center gap-2 rounded-full px-6 py-3.5 text-sm font-medium uppercase tracking-widest text-white cursor-pointer"
                >
                  <Mail className="h-4 w-4" />
                  Send Brief
                </button>
              </form>
            )}
          </div>
        </div>
      )}

      {/* Project Lightbox */}
      {activeProject && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="mina-project-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4 backdrop-blur-md"
          onClick={() => setActiveProject(null)}
        >
          <div
            className="relative max-h-[90vh] w-full max-w-4xl overflow-y-auto rounded-[32px] border-2 border-[#D7E2EA]/50 bg-[#0C0C0C] p-6 sm:p-8"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              type="button"
              onClick={() => setActiveProject(null)}
              aria-label="Close project preview"
              className="absolute right-5 top-5 rounded-full border border-[#D7E2EA]/30 p-2 text-[#D7E2EA] hover:bg-white/10 cursor-pointer"
            >
              <X className="h-5 w-5" />
            </button>

            <p className="text-xs uppercase tracking-widest text-[#D7E2EA]/60">
              {activeProject.number} · {activeProject.category}
            </p>
            <h3
              id="mina-project-title"
              className="mt-1 text-3xl sm:text-4xl font-black uppercase tracking-tight text-white"
            >
              {activeProject.name}
            </h3>
            <p className="mt-3 max-w-2xl text-sm font-light leading-relaxed text-[#D7E2EA]/80">
              {activeProject.description}
            </p>

            <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2">
              <img
                src={activeProject.col1[0]}
                alt={`${activeProject.name} preview 1`}
                referrerPolicy="no-referrer"
                className="h-56 w-full rounded-2xl object-cover bg-[#181818]"
              />
              <img
                src={activeProject.col1[1]}
                alt={`${activeProject.name} preview 2`}
                referrerPolicy="no-referrer"
                className="h-56 w-full rounded-2xl object-cover bg-[#181818]"
              />
              <img
                src={activeProject.col2}
                alt={`${activeProject.name} featured visual`}
                referrerPolicy="no-referrer"
                className="h-72 w-full rounded-2xl object-cover bg-[#181818] sm:col-span-2 sm:h-96"
              />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function HeroSection({
  contactHovered,
  onContactHover,
  onOpenContact,
}: {
  contactHovered: boolean;
  onContactHover: (hovering: boolean) => void;
  onOpenContact: () => void;
}) {
  return (
    <section
      id="mina-hero"
      className="relative flex h-screen flex-col justify-between bg-[#0C0C0C]"
      style={{ overflowX: 'clip' }}
    >
      <FadeIn as="nav" delay={0} y={-20} className="relative z-20 flex w-full items-center justify-between px-6 pt-6 md:px-10 md:pt-8">
        <a
          href="#mina-about"
          className="text-sm font-medium uppercase tracking-wider text-[#D7E2EA] transition-opacity duration-200 hover:opacity-70 md:text-lg lg:text-[1.4rem] whitespace-nowrap shrink-0"
        >
          About
        </a>
        <a
          href="#mina-services"
          className="text-sm font-medium uppercase tracking-wider text-[#D7E2EA] transition-opacity duration-200 hover:opacity-70 md:text-lg lg:text-[1.4rem] whitespace-nowrap shrink-0"
        >
          Price
        </a>
        <a
          href="#mina-projects"
          className="text-sm font-medium uppercase tracking-wider text-[#D7E2EA] transition-opacity duration-200 hover:opacity-70 md:text-lg lg:text-[1.4rem] whitespace-nowrap shrink-0"
        >
          Projects
        </a>
        <button
          type="button"
          onClick={onOpenContact}
          className="text-sm font-medium uppercase tracking-wider text-[#D7E2EA] transition-opacity duration-200 hover:opacity-70 md:text-lg lg:text-[1.4rem] whitespace-nowrap shrink-0 cursor-pointer"
        >
          Contact
        </button>
      </FadeIn>

      <div className="relative z-0 w-full overflow-hidden px-4 sm:px-6">
        <FadeIn
          as="h1"
          delay={0.15}
          y={40}
          className="hero-heading mt-6 w-full whitespace-nowrap text-center text-[14vw] font-black uppercase leading-none tracking-tight sm:mt-4 sm:text-[15vw] md:-mt-5 md:text-[16vw] lg:text-[17.5vw]"
        >
          Hi, i’m mina
        </FadeIn>
      </div>

      <LivingPortrait contactHovered={contactHovered} />

      <div className="relative z-20 flex items-end justify-between px-6 pb-7 sm:pb-8 md:px-10 md:pb-10">
        <FadeIn
          as="p"
          delay={0.35}
          y={20}
          className="max-w-[160px] font-light uppercase leading-snug tracking-wide text-[#D7E2EA] sm:max-w-[220px] md:max-w-[260px]"
          style={{ fontSize: 'clamp(0.75rem, 1.4vw, 1.5rem)' }}
        >
          a 3d creator driven by crafting striking and unforgettable projects
        </FadeIn>

        <FadeIn delay={0.5} y={20}>
          <Magnet>
            <ContactButton onClick={onOpenContact} onHoverChange={onContactHover} />
          </Magnet>
        </FadeIn>
      </div>
    </section>
  );
}

function MarqueeSection() {
  const sectionRef = React.useRef<HTMLElement | null>(null);
  const [offset, setOffset] = React.useState(0);

  React.useEffect(() => {
    const update = () => {
      const el = sectionRef.current;
      if (!el) return;
      const top = el.getBoundingClientRect().top + window.scrollY;
      setOffset((window.scrollY - top + window.innerHeight) * 0.3);
    };
    update();
    window.addEventListener('scroll', update, { passive: true });
    window.addEventListener('resize', update, { passive: true });
    return () => {
      window.removeEventListener('scroll', update);
      window.removeEventListener('resize', update);
    };
  }, []);

  const row1 = React.useMemo(() => {
    const slice = MINA_MARQUEE_URLS.slice(0, 11);
    return [...slice, ...slice, ...slice];
  }, []);

  const row2 = React.useMemo(() => {
    const slice = MINA_MARQUEE_URLS.slice(11);
    return [...slice, ...slice, ...slice];
  }, []);

  return (
    <section
      ref={sectionRef}
      className="w-full overflow-hidden bg-[#0C0C0C] pb-10 pt-24 sm:pt-32 md:pt-40"
    >
      <div className="flex flex-col gap-3">
        <div
          className="flex gap-3"
          style={{
            transform: `translateX(${offset - 200}px)`,
            willChange: 'transform',
          }}
        >
          {row1.map((url, idx) => (
            <img
              key={`r1-${idx}`}
              src={url}
              alt={`Mina 3D showcase reel frame ${idx + 1}`}
              loading="lazy"
              referrerPolicy="no-referrer"
              className="h-[270px] w-[420px] shrink-0 rounded-2xl bg-[#161616] object-cover"
            />
          ))}
        </div>
        <div
          className="flex gap-3"
          style={{
            transform: `translateX(${-(offset - 200)}px)`,
            willChange: 'transform',
          }}
        >
          {row2.map((url, idx) => (
            <img
              key={`r2-${idx}`}
              src={url}
              alt={`Mina 3D motion frame ${idx + 1}`}
              loading="lazy"
              referrerPolicy="no-referrer"
              className="h-[270px] w-[420px] shrink-0 rounded-2xl bg-[#161616] object-cover"
            />
          ))}
        </div>
      </div>
    </section>
  );
}

function AboutSection({
  onContactHover,
  onOpenContact,
}: {
  onContactHover: (hovering: boolean) => void;
  onOpenContact: () => void;
}) {
  return (
    <section
      id="mina-about"
      className="relative flex min-h-screen flex-col items-center justify-center overflow-hidden bg-[#0C0C0C] px-5 py-20 sm:px-8 md:px-10"
    >
      <FadeIn
        delay={0.1}
        x={-80}
        y={0}
        duration={0.9}
        className="pointer-events-none absolute left-[1%] top-[4%] w-[120px] sm:left-[2%] sm:w-[160px] md:left-[4%] md:w-[210px]"
      >
        <img src={MINA_ABOUT_DECOR.moon} alt="Decorative 3D moon" referrerPolicy="no-referrer" className="w-full h-auto object-contain" />
      </FadeIn>

      <FadeIn
        delay={0.25}
        x={-80}
        y={0}
        duration={0.9}
        className="pointer-events-none absolute bottom-[8%] left-[3%] w-[100px] sm:left-[6%] sm:w-[140px] md:left-[10%] md:w-[180px]"
      >
        <img src={MINA_ABOUT_DECOR.obj3d} alt="Decorative 3D shape" referrerPolicy="no-referrer" className="w-full h-auto object-contain" />
      </FadeIn>

      <FadeIn
        delay={0.15}
        x={80}
        y={0}
        duration={0.9}
        className="pointer-events-none absolute right-[1%] top-[4%] w-[120px] sm:right-[2%] sm:w-[160px] md:right-[4%] md:w-[210px]"
      >
        <img src={MINA_ABOUT_DECOR.lego} alt="Decorative 3D block" referrerPolicy="no-referrer" className="w-full h-auto object-contain" />
      </FadeIn>

      <FadeIn
        delay={0.3}
        x={80}
        y={0}
        duration={0.9}
        className="pointer-events-none absolute bottom-[8%] right-[3%] w-[130px] sm:right-[6%] sm:w-[170px] md:right-[10%] md:w-[220px]"
      >
        <img src={MINA_ABOUT_DECOR.group} alt="Decorative 3D composition" referrerPolicy="no-referrer" className="w-full h-auto object-contain" />
      </FadeIn>

      <div className="relative z-10 flex flex-col items-center gap-16 sm:gap-20 md:gap-24">
        <div className="flex flex-col items-center gap-10 sm:gap-14 md:gap-16">
          <FadeIn
            as="h2"
            delay={0}
            y={40}
            className="hero-heading text-center font-black uppercase leading-none tracking-tight"
            style={{ fontSize: 'clamp(3rem, 12vw, 160px)' }}
          >
            About me
          </FadeIn>

          <AnimatedText
            text="With more than five years of experience in design, i focus on branding, web design, and user experience, i truly enjoy working with businesses that aim to stand out and present their best image. Let's build something incredible together!"
            className="max-w-[560px] text-center font-medium leading-relaxed text-[#D7E2EA]"
            style={{ fontSize: 'clamp(1rem, 2vw, 1.35rem)' }}
          />
        </div>

        <Magnet>
          <ContactButton onClick={onOpenContact} onHoverChange={onContactHover} />
        </Magnet>
      </div>
    </section>
  );
}

function ServicesSection() {
  return (
    <section
      id="mina-services"
      className="relative rounded-t-[40px] bg-white px-5 py-20 text-[#0C0C0C] sm:rounded-t-[50px] sm:px-8 sm:py-24 md:rounded-t-[60px] md:px-10 md:py-32"
    >
      <FadeIn
        as="h2"
        delay={0}
        y={40}
        className="mb-16 text-center font-black uppercase leading-none tracking-tight text-[#0C0C0C] sm:mb-20 md:mb-28"
        style={{ fontSize: 'clamp(3rem, 12vw, 160px)' }}
      >
        Services
      </FadeIn>

      <div className="mx-auto max-w-5xl">
        {MINA_SERVICES.map((item, i) => (
          <FadeIn
            key={item.number}
            delay={i * 0.1}
            y={30}
            className="flex flex-col gap-4 py-8 sm:flex-row sm:items-center sm:gap-10 sm:py-10 md:gap-14 md:py-12"
            style={{
              borderBottom: i < MINA_SERVICES.length - 1 ? '1px solid rgba(12, 12, 12, 0.15)' : undefined,
            }}
          >
            <span
              className="font-black leading-none tracking-tight text-[#0C0C0C] shrink-0 tabular-nums"
              style={{ fontSize: 'clamp(3rem, 10vw, 140px)' }}
            >
              {item.number}
            </span>
            <div className="flex flex-col gap-2">
              <h3
                className="font-medium uppercase leading-tight text-[#0C0C0C]"
                style={{ fontSize: 'clamp(1rem, 2.2vw, 2.1rem)' }}
              >
                {item.name}
              </h3>
              <p
                className="max-w-2xl font-light leading-relaxed text-[#0C0C0C]/60"
                style={{ fontSize: 'clamp(0.85rem, 1.6vw, 1.25rem)' }}
              >
                {item.description}
              </p>
            </div>
          </FadeIn>
        ))}
      </div>
    </section>
  );
}

function ProjectCard({
  project,
  index,
  total,
  onOpen,
}: {
  project: MinaProjectItem;
  index: number;
  total: number;
  onOpen: (p: MinaProjectItem) => void;
}) {
  const containerRef = React.useRef<HTMLDivElement | null>(null);
  const { scrollYProgress } = useScroll({
    target: containerRef,
    offset: ['start start', 'end start'],
  });
  const targetScale = 1 - (total - 1 - index) * 0.03;
  const scale = useTransform(scrollYProgress, [0, 1], [1, targetScale]);

  return (
    <div ref={containerRef} className="h-[85vh] flex items-start justify-center">
      <motion.article
        style={{
          scale,
          top: `calc(6rem + ${index * 28}px)`,
          transformOrigin: 'top center',
        }}
        className="sticky w-full max-w-6xl rounded-[40px] border-2 border-[#D7E2EA] bg-[#0C0C0C] p-4 sm:rounded-[50px] sm:p-6 md:rounded-[60px] md:p-8"
      >
        <div className="flex flex-col gap-4 pb-5 sm:flex-row sm:items-center sm:justify-between sm:pb-6">
          <div className="flex items-center gap-4 sm:gap-8">
            <span
              className="font-black leading-none tracking-tight text-[#D7E2EA] tabular-nums"
              style={{ fontSize: 'clamp(3rem, 8vw, 110px)' }}
            >
              {project.number}
            </span>
            <div>
              <p className="text-xs uppercase tracking-widest text-[#D7E2EA]/65">
                {project.category}
              </p>
              <h3
                className="font-medium uppercase leading-tight text-[#D7E2EA]"
                style={{ fontSize: 'clamp(1.2rem, 2.8vw, 2.4rem)' }}
              >
                {project.name}
              </h3>
            </div>
          </div>

          <LiveProjectButton onClick={() => onOpen(project)} />
        </div>

        <div className="grid grid-cols-1 gap-3 sm:gap-4 md:grid-cols-12">
          <div className="flex flex-col gap-3 sm:gap-4 md:col-span-5">
            <img
              src={project.col1[0]}
              alt={`${project.name} detail 1`}
              loading="lazy"
              referrerPolicy="no-referrer"
              className="w-full rounded-[40px] bg-[#161616] object-cover sm:rounded-[50px] md:rounded-[60px]"
              style={{ height: 'clamp(130px, 16vw, 230px)' }}
            />
            <img
              src={project.col1[1]}
              alt={`${project.name} detail 2`}
              loading="lazy"
              referrerPolicy="no-referrer"
              className="w-full rounded-[40px] bg-[#161616] object-cover sm:rounded-[50px] md:rounded-[60px]"
              style={{ height: 'clamp(160px, 22vw, 340px)' }}
            />
          </div>
          <div className="md:col-span-7">
            <img
              src={project.col2}
              alt={`${project.name} hero render`}
              loading="lazy"
              referrerPolicy="no-referrer"
              className="h-full min-h-[260px] w-full rounded-[40px] bg-[#161616] object-cover sm:rounded-[50px] md:rounded-[60px]"
            />
          </div>
        </div>
      </motion.article>
    </div>
  );
}

function ProjectsSection({ onOpenProject }: { onOpenProject: (p: MinaProjectItem) => void }) {
  return (
    <section
      id="mina-projects"
      className="relative z-10 -mt-10 rounded-t-[40px] bg-[#0C0C0C] px-5 pb-32 pt-20 sm:-mt-12 sm:rounded-t-[50px] sm:px-8 sm:pt-24 md:-mt-14 md:rounded-t-[60px] md:px-10 md:pt-32"
    >
      <FadeIn
        as="h2"
        delay={0}
        y={40}
        className="hero-heading mb-16 text-center font-black uppercase leading-none tracking-tight sm:mb-20 md:mb-28"
        style={{ fontSize: 'clamp(3rem, 12vw, 160px)' }}
      >
        Project
      </FadeIn>

      <div className="mx-auto max-w-6xl">
        {MINA_PROJECTS.map((project, idx) => (
          <ProjectCard
            key={project.number}
            project={project}
            index={idx}
            total={MINA_PROJECTS.length}
            onOpen={onOpenProject}
          />
        ))}
      </div>
    </section>
  );
}
