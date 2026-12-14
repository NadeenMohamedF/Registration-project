import React, { useEffect, useRef, useState } from 'react';
import { Navigate, NavLink, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from './auth.jsx';
import { LanguageSwitch, useI18n } from './i18n.jsx';
import { Brand, Card, EmptyState } from './components/ui.jsx';
import AdminOverview from './pages/admin/Overview.jsx';
import Login from './pages/Login.jsx';
import Dashboard from './pages/student/Dashboard.jsx';
import Registration from './pages/student/Registration.jsx';
import Timetable from './pages/student/Timetable.jsx';
import MajorSelection from './pages/student/MajorSelection.jsx';
import Grades from './pages/student/Grades.jsx';
import Fees from './pages/student/Fees.jsx';
import Exams from './pages/student/Exams.jsx';
import Profile from './pages/student/Profile.jsx';
import AdminUsers from './pages/admin/Users.jsx';
import AdminCatalog from './pages/admin/Catalog.jsx';
import AdminTerms from './pages/admin/Terms.jsx';
import AdminExams from './pages/admin/Exams.jsx';
import ExamSeats from './pages/admin/ExamSeats.jsx';
import AdminBranching from './pages/admin/Branching.jsx';
import RoundAllocation from './pages/admin/RoundAllocation.jsx';
import AdminGrades from './pages/admin/Grades.jsx';
import AdminFees from './pages/admin/Fees.jsx';
import AdminAudit from './pages/admin/Audit.jsx';

const studentNav = [
  ['Study', [['/', 'Dashboard', '⌂'], ['/registration', 'Course registration', '⊕'], ['/timetable', 'Timetable', '▦']]],
  ['Academic records', [['/major', 'Major selection', '◇'], ['/grades', 'Grades & progress', '▤'], ['/exams', 'Exams', '▧']]],
  ['Account', [['/fees', 'Fees & payments', '○'], ['/profile', 'My profile', '◉']]],
];
const adminNav = [
  ['Administration', [['/admin', 'Overview', '⌂'], ['/admin/users', 'Users', '◉'], ['/admin/audit', 'Audit log', '≡']]],
  ['Academic operations', [['/admin/catalog', 'Catalog & curriculum', '▤'], ['/admin/terms', 'Terms & sections', '▦'],
    ['/admin/exams', 'Exams & seating', '▧'], ['/admin/branching', 'Major rounds', '◇'], ['/admin/grades', 'Grades', '✓']]],
  ['Finance', [['/admin/fees', 'Fee policies', '○']]],
];

function AccessDenied() {
  const { t } = useI18n();
  const { user } = useAuth();
  return <Page title={t("Access denied")}><Card><EmptyState title={t("This page requires a different role.")}
    action={<NavLink to={user.role === 'ADMIN' ? '/admin' : '/'} className="btn">{t("Return to your dashboard")}</NavLink>} /></Card></Page>;
}

function Layout({ children }) {
  const { t } = useI18n();
  const { user, logout } = useAuth();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);
  const menu = useRef(null);
  const close = useRef(null);
  const isAdmin = user.role === 'ADMIN';
  const nav = isAdmin ? adminNav : studentNav;
  const current = nav.flatMap(([, links]) => links).find(([to]) =>
    to === pathname || (to !== '/' && to !== '/admin' && pathname.startsWith(to + '/')))?.[1];
  const name = user.name || user.email;
  const initials = name?.trim().split(/\s+/).slice(0, 2).map((word) => word[0]?.toUpperCase()).join('');
  const closeMenu = () => { setMenuOpen(false); menu.current?.focus(); };
  useEffect(() => {
    if (!menuOpen) return;
    close.current?.focus();
    const escape = (e) => { if (e.key === 'Escape') closeMenu(); };
    document.addEventListener('keydown', escape);
    return () => document.removeEventListener('keydown', escape);
  }, [menuOpen]);
  useEffect(() => { setMenuOpen(false); window.scrollTo(0, 0); }, [pathname]);
  return <div className="layout">
    <a className="skip-link btn" href="#main">{t("Skip to content")}</a>
    {menuOpen && <button className="drawer-backdrop" tabIndex={-1} aria-label={t("Close navigation")} onClick={closeMenu} />}
    <aside id="portal-navigation" className={'sidebar' + (menuOpen ? ' is-open' : '')}>
      <Brand subtitle={isAdmin ? t("Admin workspace") : t("Student portal")} />
      <button className="drawer-close sign-out" ref={close} onClick={closeMenu} aria-label={t("Close navigation")}>×</button>
      <nav className="nav" aria-label={t("Main navigation")}>
        {nav.map(([group, links]) => <div key={group}>
          <div className="nav-title">{t(group)}</div>
          <div className="nav-links">{links.map(([to, label, icon]) => <NavLink key={to} to={to} end={to === '/' || to === '/admin'}
            onClick={() => { if (menuOpen) closeMenu(); }}>
            <span className="nav-symbol" aria-hidden="true">{icon}</span>{t(label)}
          </NavLink>)}</div>
        </div>)}
      </nav>
      <div className="who"><div className="who-inner">
        <span className="avatar" aria-hidden="true">{initials}</span>
        <div className="who-name">{name}<small>{isAdmin ? t("Administrator") : t("Student")}</small></div>
        <button className="sign-out small" onClick={() => { logout(); navigate('/login'); }}>{t("Sign out")}</button>
      </div></div>
    </aside>
    <div className="main">
      <header className="workspace-bar">
        <div className="row"><button ref={menu} className="menu-toggle ghost small" aria-controls="portal-navigation"
          aria-expanded={menuOpen} onClick={() => setMenuOpen(true)}><span aria-hidden="true">☰&nbsp;</span>{t('Menu')}</button>
          <NavLink to={isAdmin ? '/admin' : '/'}>{isAdmin ? t("Admin workspace") : t("Student portal")}</NavLink>
          {current && <span className="workspace-crumb muted">/ &nbsp;{t(current)}</span>}</div>
        <div className="workspace-tools"><bdi className="workspace-user">{user.email}</bdi><LanguageSwitch /></div>
      </header>
      <main id="main" tabIndex={-1}>{children}</main>
    </div>
  </div>;
}

export const Page = ({ title, description, actions, children }) => <div className="content">
  <header className="page-header">
    <div><h1>{title}</h1>{description && <p>{description}</p>}</div>
    {actions && <div className="row">{actions}</div>}
  </header>
  {children}
</div>;

function Guard({ role, children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (user.role !== role) return <AccessDenied />;
  return children;
}

export default function App() {
  const { user } = useAuth();
  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }
  const home = user.role === 'ADMIN' ? '/admin' : '/';
  const S = (el) => <Guard role="STUDENT">{el}</Guard>;
  const A = (el) => <Guard role="ADMIN">{el}</Guard>;
  return (
    <Layout>
      <Routes>
        <Route path="/login" element={<Navigate to={home} replace />} />
        <Route path="/" element={user.role === 'ADMIN' ? <Navigate to="/admin" replace /> : <Dashboard />} />
        <Route path="/registration" element={S(<Registration />)} />
        <Route path="/timetable" element={S(<Timetable />)} />
        <Route path="/major" element={S(<MajorSelection />)} />
        <Route path="/grades" element={S(<Grades />)} />
        <Route path="/fees" element={S(<Fees />)} />
        <Route path="/exams" element={S(<Exams />)} />
        <Route path="/profile" element={S(<Profile />)} />
        <Route path="/admin" element={A(<AdminOverview />)} />
        <Route path="/admin/users" element={A(<AdminUsers />)} />
        <Route path="/admin/catalog" element={A(<AdminCatalog />)} />
        <Route path="/admin/terms" element={A(<AdminTerms />)} />
        <Route path="/admin/exams" element={A(<AdminExams />)} />
        <Route path="/admin/exams/:termId/:examId/seats" element={A(<ExamSeats />)} />
        <Route path="/admin/branching" element={A(<AdminBranching />)} />
        <Route path="/admin/branching/:roundId/allocation" element={A(<RoundAllocation />)} />
        <Route path="/admin/grades" element={A(<AdminGrades />)} />
        <Route path="/admin/fees" element={A(<AdminFees />)} />
        <Route path="/admin/audit" element={A(<AdminAudit />)} />
        <Route path="*" element={<Navigate to={home} replace />} />
      </Routes>
    </Layout>
  );
}
