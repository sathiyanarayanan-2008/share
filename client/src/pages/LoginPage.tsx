import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../api/client';
import {
  Utensils,
  HeartHandshake,
  Truck,
  Lock,
  Mail,
  ArrowRight,
  AlertCircle,
  Sparkles,
  KeyRound,
  CheckCircle2,
  Copy,
  ShieldCheck
} from 'lucide-react';
import { Role, User } from '../types';

type AuthMode = 'LOGIN' | 'CREATE_PASSWORD' | 'FORGOT_PASSWORD';

export const LoginPage: React.FC = () => {
  const { login, demoLogin, setupPassword } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState<AuthMode>('LOGIN');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [resetCode, setResetCode] = useState('');
  const [resetRequested, setResetRequested] = useState(false);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);
  const [recoveryKeyShown, setRecoveryKeyShown] = useState<string | null>(null);
  const [pendingDashboardUser, setPendingDashboardUser] = useState<User | null>(null);
  const [copiedKey, setCopiedKey] = useState(false);

  const routeByRole = (role: Role) => {
    switch (role) {
      case 'DONOR':
        navigate('/donor');
        break;
      case 'NGO':
        navigate('/ngo');
        break;
      case 'VOLUNTEER':
        navigate('/volunteer');
        break;
      case 'ADMIN':
        navigate('/admin');
        break;
      default:
        navigate('/');
    }
  };

  const switchMode = (nextMode: AuthMode) => {
    setMode(nextMode);
    setError(null);
    setInfoMsg(null);
    setRecoveryKeyShown(null);
    setPendingDashboardUser(null);
    setCopiedKey(false);
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfoMsg(null);
    setLoading(true);

    try {
      const user = await login(email, password);
      routeByRole(user.role);
    } catch (err: any) {
      const msg: string = err.response?.data?.message || 'Invalid email or password';
      if (msg.includes('PASSWORD_SETUP_REQUIRED')) {
        setMode('CREATE_PASSWORD');
        setInfoMsg('First-time setup required for this account. Create your password below.');
      } else {
        setError(msg);
      }
    } finally {
      setLoading(false);
    }
  };

  const handleCreatePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfoMsg(null);

    if (newPassword.length < 6) {
      setError('Password must be at least 6 characters.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      const result = await setupPassword(email, newPassword);
      if (result.recoveryKey) {
        setRecoveryKeyShown(result.recoveryKey);
        setPendingDashboardUser(result.user);
        setInfoMsg('Password created successfully! Save your backup Recovery Key before continuing.');
      } else {
        routeByRole(result.user.role);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to create password');
    } finally {
      setLoading(false);
    }
  };

  const handleSendResetCode = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfoMsg(null);
    setLoading(true);

    try {
      const res = await api.post('/auth/forgot-password', { email });
      setResetRequested(true);
      setInfoMsg(res.data?.message || 'Enter your reset code or saved Recovery Key below.');
    } catch (err: any) {
      setError(err.response?.data?.message || 'Could not process reset request');
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfoMsg(null);

    if (newPassword.length < 6) {
      setError('New password must be at least 6 characters.');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);
    try {
      const res = await api.post('/auth/reset-password', {
        email,
        resetCodeOrRecoveryKey: resetCode,
        newPassword,
      });
      if (res.data?.recoveryKey) {
        setRecoveryKeyShown(res.data.recoveryKey);
      }
      setInfoMsg(res.data?.message || 'Password updated successfully! You can now Sign In.');
      setResetCode('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err: any) {
      setError(err.response?.data?.message || 'Invalid or expired reset code / recovery key');
    } finally {
      setLoading(false);
    }
  };

  const handleDemo = async (role: Role) => {
    setError(null);
    setLoading(true);
    try {
      const user = await demoLogin(role);
      routeByRole(user.role);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Demo login failed');
    } finally {
      setLoading(false);
    }
  };

  const copyRecoveryKey = () => {
    if (!recoveryKeyShown) return;
    navigator.clipboard.writeText(recoveryKeyShown);
    setCopiedKey(true);
    setTimeout(() => setCopiedKey(false), 2000);
  };

  return (
    <div className="min-h-[80vh] flex items-center justify-center px-4 py-12">
      <div className="max-w-md w-full space-y-6">
        <div className="text-center">
          <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-emerald-400 to-teal-500 p-0.5 shadow-glow-emerald mx-auto mb-3">
            <div className="w-full h-full bg-navy-950 rounded-[14px] flex items-center justify-center">
              <Utensils className="w-6 h-6 text-emerald-400" />
            </div>
          </div>
          <h1 className="text-2xl font-black text-white">Sign In to ShareBite</h1>
          <p className="text-xs text-slate-400 mt-1">
            Access your food rescue dashboard and tracking tools
          </p>
        </div>

        {/* 1-Click Demo Logins for Hackathon Evaluators */}
        <div className="card-3d rounded-2xl p-4 bg-navy-900 border border-teal-500/30">
          <div className="flex items-center gap-1.5 text-xs font-bold text-teal-300 mb-2.5">
            <Sparkles className="w-3.5 h-3.5" />
            <span>Hackathon Evaluator 1-Click Access</span>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 text-xs">
            <button
              onClick={() => handleDemo('DONOR')}
              type="button"
              className="p-2.5 rounded-xl bg-navy-950 hover:bg-emerald-950/60 border border-slate-700/80 hover:border-emerald-500/50 text-slate-200 hover:text-emerald-300 font-semibold flex items-center justify-center gap-2 transition-all"
            >
              <Utensils className="w-4 h-4 text-emerald-400" />
              <span>Donor</span>
            </button>
            <button
              onClick={() => handleDemo('NGO')}
              type="button"
              className="p-2.5 rounded-xl bg-navy-950 hover:bg-teal-950/60 border border-slate-700/80 hover:border-teal-500/50 text-slate-200 hover:text-teal-300 font-semibold flex items-center justify-center gap-2 transition-all"
            >
              <HeartHandshake className="w-4 h-4 text-teal-400" />
              <span>NGO Pantry</span>
            </button>
            <button
              onClick={() => handleDemo('VOLUNTEER')}
              type="button"
              className="p-2.5 rounded-xl bg-navy-950 hover:bg-amber-950/60 border border-slate-700/80 hover:border-amber-500/50 text-slate-200 hover:text-amber-300 font-semibold flex items-center justify-center gap-2 transition-all"
            >
              <Truck className="w-4 h-4 text-amber-400" />
              <span>Volunteer</span>
            </button>
          </div>
        </div>

        {/* Auth Card with Sign In / Create Password / Forgot Password Tabs */}
        <div className="card-3d rounded-2xl p-6 bg-navy-900 border border-slate-700/80 space-y-4">
          <div className="grid grid-cols-3 gap-1 p-1 bg-navy-950 border border-slate-800 rounded-xl text-[11px] font-bold">
            <button
              type="button"
              onClick={() => switchMode('LOGIN')}
              className={`py-2 rounded-lg transition-colors ${
                mode === 'LOGIN' ? 'bg-teal-500 text-navy-950' : 'text-slate-400 hover:text-white'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => switchMode('CREATE_PASSWORD')}
              className={`py-2 rounded-lg transition-colors ${
                mode === 'CREATE_PASSWORD' ? 'bg-teal-500 text-navy-950' : 'text-slate-400 hover:text-white'
              }`}
            >
              Create Password
            </button>
            <button
              type="button"
              onClick={() => switchMode('FORGOT_PASSWORD')}
              className={`py-2 rounded-lg transition-colors ${
                mode === 'FORGOT_PASSWORD' ? 'bg-teal-500 text-navy-950' : 'text-slate-400 hover:text-white'
              }`}
            >
              Forgot Password
            </button>
          </div>

          {error && (
            <div className="p-3 rounded-xl bg-rose-950/60 border border-rose-800 text-rose-300 text-xs flex items-center gap-2">
              <AlertCircle className="w-4 h-4 flex-shrink-0" />
              <span>{error}</span>
            </div>
          )}

          {infoMsg && (
            <div className="p-3 rounded-xl bg-emerald-950/50 border border-emerald-700/60 text-emerald-300 text-xs flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
              <span>{infoMsg}</span>
            </div>
          )}

          {/* One-Time Recovery Key Display */}
          {recoveryKeyShown && (
            <div className="p-4 rounded-xl bg-amber-950/60 border border-amber-500/50 space-y-2.5">
              <div className="flex items-center gap-1.5 text-xs font-bold text-amber-300">
                <ShieldCheck className="w-4 h-4" />
                <span>Save Your One-Time Backup Recovery Key</span>
              </div>
              <p className="text-[11px] text-slate-300 leading-relaxed">
                Keep this key somewhere safe. You can use it in <strong>Forgot Password</strong> anytime to reset your password even without an email server:
              </p>
              <div className="flex items-center justify-between gap-2 p-2.5 rounded-lg bg-navy-950 border border-slate-700 font-mono text-xs text-white">
                <span className="select-all">{recoveryKeyShown}</span>
                <button
                  type="button"
                  onClick={copyRecoveryKey}
                  className="px-2 py-1 rounded bg-slate-800 hover:bg-slate-700 text-teal-300 text-[11px] font-sans font-semibold flex items-center gap-1"
                >
                  <Copy className="w-3 h-3" />
                  <span>{copiedKey ? 'Copied!' : 'Copy'}</span>
                </button>
              </div>
              {pendingDashboardUser ? (
                <button
                  type="button"
                  onClick={() => routeByRole(pendingDashboardUser.role)}
                  className="w-full btn-3d-primary py-2.5 rounded-xl text-xs font-bold text-navy-950 flex items-center justify-center gap-2"
                >
                  <span>Continue to {pendingDashboardUser.role} Portal</span>
                  <ArrowRight className="w-4 h-4" />
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => switchMode('LOGIN')}
                  className="w-full btn-3d-primary py-2.5 rounded-xl text-xs font-bold text-navy-950 flex items-center justify-center gap-2"
                >
                  <span>Go to Sign In</span>
                  <ArrowRight className="w-4 h-4" />
                </button>
              )}
            </div>
          )}

          {/* SIGN IN FORM */}
          {mode === 'LOGIN' && !recoveryKeyShown && (
            <form onSubmit={handleLogin} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Email Address
                </label>
                <div className="relative">
                  <Mail className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="e.g. donor@sharebite.demo"
                    className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="block text-xs font-semibold text-slate-300">
                    Password
                  </label>
                  <button
                    type="button"
                    onClick={() => switchMode('FORGOT_PASSWORD')}
                    className="text-[11px] text-teal-400 hover:underline font-medium"
                  >
                    Forgot password?
                  </button>
                </div>
                <div className="relative">
                  <Lock className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                  <input
                    type="password"
                    required
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="••••••••"
                    className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                  />
                </div>
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full btn-3d-primary py-2.5 rounded-xl text-xs font-bold text-navy-950 flex items-center justify-center gap-2 disabled:opacity-50"
              >
                <span>{loading ? 'Authenticating...' : 'Sign In'}</span>
                <ArrowRight className="w-4 h-4" />
              </button>
            </form>
          )}

          {/* CREATE INITIAL PASSWORD FORM */}
          {mode === 'CREATE_PASSWORD' && !recoveryKeyShown && (
            <form onSubmit={handleCreatePassword} className="space-y-4">
              <p className="text-[11px] text-slate-400 leading-relaxed">
                For first-time Admin or pre-provisioned account activation, enter your registered email and choose your password.
              </p>

              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Account Email
                </label>
                <div className="relative">
                  <Mail className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                  <input
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="Enter your provisioned email"
                    className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Create Password (min. 6 characters)
                </label>
                <div className="relative">
                  <Lock className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                  <input
                    type="password"
                    required
                    minLength={6}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="••••••••"
                    className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Confirm Password
                </label>
                <div className="relative">
                  <Lock className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                  <input
                    type="password"
                    required
                    minLength={6}
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    placeholder="••••••••"
                    className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                  />
                </div>
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full btn-3d-primary py-2.5 rounded-xl text-xs font-bold text-navy-950 flex items-center justify-center gap-2 disabled:opacity-50"
              >
                <span>{loading ? 'Creating Password...' : 'Create Password & Sign In'}</span>
                <ArrowRight className="w-4 h-4" />
              </button>
            </form>
          )}

          {/* FORGOT PASSWORD FLOW */}
          {mode === 'FORGOT_PASSWORD' && !recoveryKeyShown && (
            <div className="space-y-4">
              <form onSubmit={handleSendResetCode} className="space-y-3">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                    Registered Email
                  </label>
                  <div className="relative">
                    <Mail className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                    <input
                      type="email"
                      required
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="Enter your account email"
                      className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                    />
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full btn-3d-secondary py-2 rounded-xl text-xs font-bold text-teal-300 flex items-center justify-center gap-2 disabled:opacity-50"
                >
                  <KeyRound className="w-3.5 h-3.5" />
                  <span>{resetRequested ? 'Resend Email Reset Code' : 'Request Email Reset Code'}</span>
                </button>
              </form>

              <form onSubmit={handleResetPassword} className="space-y-3 pt-3 border-t border-slate-800">
                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                    6-Digit Email Code or Backup Recovery Key
                  </label>
                  <div className="relative">
                    <KeyRound className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                    <input
                      type="text"
                      required
                      value={resetCode}
                      onChange={(e) => setResetCode(e.target.value)}
                      placeholder="e.g. 482910 or SB-REC-XXXX-XXXX-XXXX"
                      className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white font-mono text-xs focus:border-teal-500 focus:outline-none"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                    New Password
                  </label>
                  <div className="relative">
                    <Lock className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                    <input
                      type="password"
                      required
                      minLength={6}
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      placeholder="••••••••"
                      className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                    Confirm New Password
                  </label>
                  <div className="relative">
                    <Lock className="w-4 h-4 text-slate-500 absolute left-3 top-3" />
                    <input
                      type="password"
                      required
                      minLength={6}
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      placeholder="••••••••"
                      className="w-full pl-9 pr-3 py-2.5 bg-navy-950 border border-slate-700 rounded-xl text-white text-xs focus:border-teal-500 focus:outline-none"
                    />
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full btn-3d-primary py-2.5 rounded-xl text-xs font-bold text-navy-950 flex items-center justify-center gap-2 disabled:opacity-50"
                >
                  <span>{loading ? 'Updating Password...' : 'Reset Password'}</span>
                  <ArrowRight className="w-4 h-4" />
                </button>
              </form>
            </div>
          )}

          <div className="pt-2 text-center text-xs text-slate-400">
            Don't have an account?{' '}
            <Link to="/register" className="text-teal-400 hover:underline font-semibold">
              Register now
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
};
